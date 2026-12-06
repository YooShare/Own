#!/usr/bin/env python3
"""Bounded read-only DEX evidence probe; does not execute an APK or export whole DEXes."""
import argparse
import json
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from scripts.apk_evidence.dex import Dex


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk', nargs='?', type=Path, default=ROOT / 'WX/weixin8081android3220_0x28005111_arm64.apk')
    parser.add_argument('--owner', action='append', default=[])
    parser.add_argument('--anchor', action='append', default=[])
    parser.add_argument('--calls', action='append', default=[])
    parser.add_argument('--body', action='append', default=[])
    parser.add_argument('--limit', type=int, default=40)
    parser.add_argument('--member', default='.*', help='Regex narrowing members of selected owners')
    parser.add_argument('--inspect-members', action='store_true')
    parser.add_argument('--pc-end', type=int, default=256, help='Maximum raw instruction PC for --body')
    args = parser.parse_args()
    if not (args.owner or args.anchor or args.calls or args.body):
        parser.error('at least one narrow owner/anchor/calls/body selector is required')
    if not 1 <= args.limit <= 120:
        parser.error('--limit must be in 1..120')
    count = 0
    with zipfile.ZipFile(args.apk) as archive:
        for name in sorted(n for n in archive.namelist() if re.fullmatch(r'classes(?:\d+)?\.dex', n)):
            dex = Dex(archive.read(name), name)
            anchor_ids = {i for i, s in enumerate(dex.strings) if any(v in s for v in args.anchor)}
            call_ids = {i for i in range(len(dex.methods)) if any(v in dex.method(i) for v in args.calls)}
            for definition, data in dex.classes():
                owner = definition['descriptor']
                selected = owner in args.owner
                if not (selected or anchor_ids or call_ids or any(v.startswith(owner + '->') for v in args.body)):
                    continue
                fields, methods = dex.members(data)
                if selected:
                    selected_methods = [dex.method(i) for i, _, _ in methods if re.search(args.member, dex.method(i))]
                    print(json.dumps({'class': definition, 'dex': name, 'methods': selected_methods[:args.limit], 'method_count': len(selected_methods)}, ensure_ascii=False))
                for index, access, code in methods:
                    signature = dex.method(index)
                    if selected and args.inspect_members and not re.search(args.member, signature):
                        continue
                    hit = signature in args.body or (selected and args.inspect_members and re.search(args.member, signature))
                    if not hit and code and (anchor_ids or call_ids):
                        for _, op, _, off, _ in dex.instructions(code):
                            if op in (0x1a, 0x1b) and (dex.u16(off + 2) if op == 0x1a else dex.u32(off + 2)) in anchor_ids:
                                hit = True
                                break
                            if (0x6e <= op <= 0x72 or 0x74 <= op <= 0x78) and dex.u16(off + 2) in call_ids:
                                hit = True
                                break
                    if not hit or (args.calls and not selected and not re.search(args.member, signature)):
                        continue
                    result = dex.evidence(index, access, code)
                    result['type_uses'] = [{'pc': pc, 'op': hex(op), 'descriptor': dex.types[dex.u16(off + 2)]} for pc, op, _, off, _ in dex.instructions(code) if op in (0x1c, 0x1f, 0x22)][:24]
                    result['call_hits'] = [s for s in result['invokes'] if any(v in s for v in args.calls)]
                    result['anchor_hits'] = [s for s in result['strings'] if any(v in s for v in args.anchor)]
                    for key in ('strings', 'invokes', 'fields'):
                        result[key] = result[key][:24]
                    if signature in args.body:
                        result['registers'] = dex.u16(code)
                        result['ins'] = dex.u16(code + 2)
                        result['units'] = [{'pc': pc, 'op': hex(op), 'words': [hex(dex.u16(off + j * 2)) for j in range(width)]} for pc, op, _, off, width in dex.instructions(code) if pc <= args.pc_end]
                    print(json.dumps(result, ensure_ascii=False))
                    count += 1
                    if count >= args.limit:
                        print('Output bounded at --limit=' + str(args.limit))
                        return


if __name__ == '__main__':
    main()
