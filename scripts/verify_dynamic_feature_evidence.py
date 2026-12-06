#!/usr/bin/env python3
"""Read-only bounded 78/80/81 anchor/shape evidence; no APK execution or Gradle."""
import argparse
import json
from pathlib import Path
import re
import sys
import zipfile
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from scripts.apk_evidence.dex import Dex
ANCHORS = {
    'bind': ['MicroMsg.ChattingDataAdapterV3', '_onBindViewHolder[', 'msgInfo'],
    'payload': ['holder', 'payloads'],
    'quote': ['invalid quote msg id'],
    'sns': ['enableFlutterSNSPage', 'com.tencent.mm.plugin.sns.router.SnsRouter'],
    'qbar': ['MicroMsg.QBarStringHandler', 'key_offline_scan_show_tips'],
    'emoji': ['CustomEmojiMaxSize'],
    'finder': ['/cgi-bin/micromsg-bin/findergetcommentdetail'],
    'finder_caller': ['tryGetFinderObject'],
}
def collect(apk):
    hits = {key: [] for key in ANCHORS}
    definitions = {}
    with zipfile.ZipFile(apk) as archive:
        for name in sorted(n for n in archive.namelist() if re.fullmatch(r'classes(?:\d+)?\.dex', n)):
            raw = archive.read(name)
            if not any(a.encode() in raw for values in ANCHORS.values() for a in values):
                continue
            dex = Dex(raw, name)
            for definition, cd in dex.classes():
                fields, records = dex.members(cd)
                definition['fields'] = [f['signature'] for f in fields]
                definition['methods'] = [dex.method(record[0]) for record in records]
                definitions[definition['descriptor']] = definition
                for record in records:
                    if not record[2]:
                        continue
                    # Inspect only const-string instruction operands before expanding calls/fields.
                    strings = []
                    for _, op, _, off, _ in dex.instructions(record[2]):
                        if op in (0x1a, 0x1b):
                            strings.append(dex.strings[dex.u16(off + 2) if op == 0x1a else dex.u32(off + 2)])
                    kinds = [key for key, anchors in ANCHORS.items()
                             if all(any(a in s for s in strings) for a in anchors)]
                    if not kinds:
                        continue
                    evidence = dex.evidence(*record)
                    for key in kinds:
                        if key == 'payload' and 'WxRecyclerAdapter;' not in evidence['signature']:
                            continue
                        hits[key].append({
                            'signature': evidence['signature'], 'access': evidence['access'],
                            'super': definition['super'], 'dex': name,
                            'strings': [s for s in strings if any(a in s for a in ANCHORS[key])],
                            'exact_strings': strings,
                            'native_mask': any(op == 0x13 and dex.u16(off + 2) == 0xdfc0
                                               for _, op, _, off, _ in dex.instructions(record[2])),
                            'invokes': evidence['invokes'][:90],
                        })
    # Include selected type role definitions without dumping arbitrary classes.
    roles = set()
    for key in ('qbar', 'bind', 'finder', 'quote'):
        for hit in hits[key]:
            roles.update(re.findall(r'L[^;]+;', hit['signature'].split('->', 1)[1]))
    def concrete(hit, proto, static=False):
        return hit['signature'].endswith(proto) and bool(hit['access'] & 8) == static and not hit['access'] & 0x400
    sns = [h for h in hits['sns'] if concrete(h, '()Z') and h['access'] & 1 and
           all(a in h['exact_strings'] for a in ANCHORS['sns']) and
           'Lcom/tencent/mm/plugin/sns/ui/monitor/SnsMethodCalculate;->markStartTimeMs(Ljava/lang/String;Ljava/lang/String;)V' in h['invokes'] and
           not any(call.startswith(h['signature'].split('->')[0] + '->') and call.endswith('()Z') for call in h['invokes'])]
    emoji = [h for h in hits['emoji'] if concrete(h, '()I', True) and h['access'] & 1 and 'CustomEmojiMaxSize' in h['exact_strings']]
    quote = []
    for hit in hits['quote']:
        extra = re.findall(r'L[^;]+;', hit['signature'].split('->', 1)[1])[-1]
        methods = definitions.get(extra, {}).get('methods', [])
        if any(m.endswith('->getMd5()Ljava/lang/String;') for m in methods) and any(m.endswith('->getEndIndex()I') for m in methods):
            quote.append(hit)
    finder = [h for h in hits['finder'] if any(c['native_mask'] and '(JLjava/lang/String;I)' in c['signature'] and
              h['signature'] in c['invokes'] for c in hits['finder_caller'])]
    selected = {'sns': sns, 'emoji': emoji, 'quote': quote, 'finder_native_mask': finder}
    for key, values in selected.items():
        if len(values) != 1:
            raise AssertionError(apk.name + ' expected unique ' + key + ': ' + str([h['signature'] for h in values]))
    return {'apk': apk.name, 'counts': {key: len(value) for key, value in hits.items()},
            'selected': {key: [h['signature'] for h in values] for key, values in selected.items()},
            'hits': hits, 'roles': {key: definitions[key] for key in sorted(roles) if key in definitions}}
def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--apk', type=Path, action='append')
    parser.add_argument('--out', type=Path)
    args = parser.parse_args()
    apks = args.apk or sorted((ROOT / 'WX').glob('*.apk'))
    result = [collect(apk) for apk in apks]
    for item in result:
        print(item['apk'] + ': ' + json.dumps(item['counts']))
        for key in ('bind', 'quote', 'sns', 'qbar', 'emoji', 'finder'):
            for hit in item['hits'][key]:
                print('  ' + key + ' ' + hit['signature'])
    if args.out:
        args.out.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
if __name__ == '__main__':
    main()
