"""Audit Git-visible Own upload candidates without printing credential values."""
from pathlib import Path
import argparse
import json
import re
import subprocess

ROOT = Path(__file__).resolve().parents[1]
ALLOWED_ROOTS={'app','docs','scripts','server','third_party','gradle','evidence'}
ALLOWED_FILES={'.gitignore','.gitattributes','AGENTS.md','CHANGELOG.md','README.md','SETUP-STATUS.md',
               'Start-OwnDev.cmd','build.gradle.kts','settings.gradle.kts','gradle.properties','gradlew','gradlew.bat','NOTICE.md','LICENSE'}
PROHIBITED_PARTS={'.dev-tools','.own-local','.gradle','.kotlin','build','dist','WX','.reverse','.test-work','node_modules','.git'}
PRIVATE_SUFFIXES={'.jks','.keystore','.p12','.pem','.apk','.aab','.db','.sqlite','.sqlite3','.log','.kva','.kvb','.kvc','.dpapi'}
TEXT_SUFFIXES={'.java','.kt','.kts','.py','.js','.cjs','.json','.xml','.md','.sh','.ps1','.properties','.toml','.yml','.yaml','.txt','.pro','.map','.c','.h','.rs'}
PATTERNS={
 'private-key-header':re.compile(r'^-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----',re.M),
 'github-token':re.compile(r'\b(?:gh[pousr]_[A-Za-z0-9]{32,}|github_pat_[A-Za-z0-9_]{40,})\b'),
 'aws-access-key':re.compile(r'\bAKIA[0-9A-Z]{16}\b'),
}


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--staged',action='store_true')
    parser.add_argument('--report',type=Path)
    args=parser.parse_args()
    command=['git','diff','--cached','--name-only','-z'] if args.staged else ['git','ls-files','--cached','--others','--exclude-standard','-z']
    raw=subprocess.check_output(command,cwd=ROOT)
    paths=sorted(set(p.decode('utf-8') for p in raw.split(b'\0') if p))
    problems=[]; total=0
    for rel in paths:
        path=Path(rel); parts=path.parts; source=ROOT/path
        if set(parts)&PROHIBITED_PARTS or path.suffix.lower() in PRIVATE_SUFFIXES:
            problems.append({'path':rel,'reason':'private/local/generated path'});continue
        if parts[0] not in ALLOWED_ROOTS and rel not in ALLOWED_FILES:
            problems.append({'path':rel,'reason':'unexpected top-level path'});continue
        if rel.startswith('.github/workflows/'):
            problems.append({'path':rel,'reason':'unrequested root workflow'});continue
        if not source.is_file():
            problems.append({'path':rel,'reason':'candidate is not an existing regular file'});continue
        size=source.stat().st_size;total+=size
        if size>=100*1024*1024: problems.append({'path':rel,'reason':'GitHub file size limit'})
        if path.suffix.lower() not in TEXT_SUFFIXES or size>4*1024*1024:continue
        text=source.read_text(encoding='utf-8',errors='replace')
        for label,pattern in PATTERNS.items():
            for match in pattern.finditer(text):
                problems.append({'path':rel,'line':text.count('\n',0,match.start())+1,'reason':label})
    result={'status':'PASS' if not problems else 'FAIL','staged':args.staged,'files':len(paths),'bytes':total,'problems':problems}
    if args.report:
        args.report.parent.mkdir(parents=True,exist_ok=True)
        args.report.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(result,ensure_ascii=False,indent=2))
    if problems: raise SystemExit(1)


if __name__=='__main__':main()
