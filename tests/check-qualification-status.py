#!/usr/bin/env python3
"""Judge physical qualification evidence for one build. Never infers or fills measurements.

Usage: python3 tests/check-qualification-status.py [--dir qualification] [--json verdict.json]
Exit 0 = the evidence is complete and passing for every claimed target; 2 = missing or failing.
Informational in development builds; BUILD_PLAY_BUNDLE_ON_NAS.sh fails on it only when
VINYL_REQUIRE_QUALIFICATION=1.

The cases are fixed here, not by the rows a form happens to hold. Every record is bound to the build in
tests/release-info.json through qualification/release-record.json and each form's build column.
"""
import argparse, csv, importlib.util, json, math, re, sys
from datetime import date
from pathlib import Path
root=Path(__file__).resolve().parents[1]
MAX_OFFSET_MM=0.5
# (style, longest artwork side in inches, sheets). 10 in is the largest size whose marked sheet stays in 11 x 11 in.
BASE_CASES=(('Shapes',6,8),('Lines',10,8),('Multilayer (Tonal Stencil)',10,6))
CASES={'Cricut':BASE_CASES+(('Poster nine-layer',10,9),('Snipped layered style with holes',6,4)),
       'Silhouette':BASE_CASES}
MEASURED={'Cricut':'svg_','Silhouette':'dxf_'}
FILLED=('cutter_software_version','material','blade','pressure_or_force','operator')
COLUMNS=('cutter','style','width_in','layers','attempt','sheets_cut','cut_clean','weed_clean',
         'registration_offset_mm','app_build','date')+FILLED

def load(name,path):
    spec=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m);return m
imports=load('qualify_cutter_import',root/'tests/qualify-cutter-import.py')
portraits=load('check_portrait_quality',root/'qualification/check-portrait-quality.py')

def number(text):
    try:value=float((text or '').strip())
    except ValueError:return None
    return value if math.isfinite(value) else None
def whole(text):
    text=(text or '').strip()
    return int(text) if re.fullmatch(r'[0-9]{1,6}',text) else None

def check_record(path,code):
    """@return (problems, record) for the build the evidence claims to describe."""
    try:record=json.loads(path.read_text(encoding='utf-8'))
    except (OSError,ValueError) as error:return [f'release-record.json unreadable: {error}'],{}
    if not isinstance(record,dict):return ['release-record.json is not an object'],{}
    problems=[]
    if record.get('versionCode')!=code:problems.append(f"release-record.json describes build {record.get('versionCode')}, not {code}")
    if not re.fullmatch(r'[0-9a-f]{40}',str(record.get('commit') or '')):problems.append('release-record.json: commit missing')
    if not re.fullmatch(r'[0-9a-f]{64}',str(record.get('apkSha256') or '')):problems.append('release-record.json: apkSha256 missing')
    targets=record.get('claimedTargets')
    if not isinstance(targets,list) or not targets or len(set(map(str,targets)))!=len(targets) or not set(map(str,targets))<=set(CASES):
        problems.append('release-record.json: claimedTargets must list Cricut, Silhouette or both');record['claimedTargets']=sorted(CASES)
    return problems,record

def check_cuts(path,code,targets):
    """The last attempt at each required case decides; earlier failed attempts stay in the log."""
    try:
        with path.open(encoding='utf-8',newline='') as stream:
            reader=csv.DictReader(stream);rows=list(reader)
            if not set(COLUMNS)<=set(reader.fieldnames or ()):return ['physical-cut-log.csv: columns missing: '+', '.join(sorted(set(COLUMNS)-set(reader.fieldnames or ())))],0
    except (OSError,UnicodeError,csv.Error) as error:return [f'physical-cut-log.csv unreadable: {error}'],0
    problems=[];attempts={}
    known={(cutter,)+case for cutter,cases in CASES.items() for case in cases}
    for line,row in enumerate(rows,2):
        case=((row['cutter'] or '').strip(),(row['style'] or '').strip(),number(row['width_in']),whole(row['layers']))
        attempt=whole(row['attempt'])
        if case not in known:problems.append(f'physical-cut-log.csv line {line}: not a required case');continue
        if not attempt:problems.append(f'physical-cut-log.csv line {line}: attempt must be 1, 2, 3...');continue
        if attempt in attempts.setdefault(case,{}):problems.append(f'physical-cut-log.csv line {line}: duplicate attempt {attempt}');continue
        attempts[case][attempt]=row
    passed=0
    for cutter in targets:
        for case in CASES[cutter]:
            label=f'{cutter} {case[0]} {case[1]} in';found=attempts.get((cutter,)+case)
            if not found:problems.append(label+': no record');continue
            row=found[max(found)];bad=[]
            blank=[k for k in FILLED if not (row[k] or '').strip()]
            if blank:bad.append('blank '+', '.join(blank))
            if (row['app_build'] or '').strip()!=str(code):bad.append(f"app_build is {(row['app_build'] or '').strip() or 'blank'}, not {code}")
            try:
                if date.fromisoformat((row['date'] or '').strip())>date.today():bad.append('date is in the future')
            except ValueError:bad.append('date must be YYYY-MM-DD')
            if whole(row['sheets_cut'])!=case[2]:bad.append(f"sheets_cut is {(row['sheets_cut'] or '').strip() or 'blank'}, not {case[2]}")
            for key in ('cut_clean','weed_clean'):
                if (row[key] or '').strip().upper()!='PASS':bad.append(key+' is not PASS')
            offset=number(row['registration_offset_mm'])
            if offset is None or not 0<=offset<=MAX_OFFSET_MM:bad.append(f'registration_offset_mm must be 0 to {MAX_OFFSET_MM}')
            if bad:problems.append(label+': '+'; '.join(bad))
            else:passed+=1
    return problems,passed

def judge(folder):
    info=json.loads((root/'tests/release-info.json').read_text());code=info['versionCode']
    problems,record=check_record(folder/'release-record.json',code)
    targets=[t for t in CASES if t in record.get('claimedTargets',CASES)]
    print('Claimed targets:',', '.join(targets))
    print('0. Build identity:','NOT QUALIFIED' if problems else 'PASS')
    names=[n for n in imports.CANONICAL if n.startswith(tuple(MEASURED[t] for t in targets))]
    try:found=imports.problems(folder/'cutter-measurements.csv',names,code)
    except (OSError,ValueError) as error:found=[str(error)]
    print('1. Import scale/registration measurements:','NOT QUALIFIED' if found else 'PASS');problems+=['cutter-measurements.csv: '+p for p in found]
    try:found=portraits.problems(folder/'portrait-quality-results.csv',code)
    except (OSError,ValueError) as error:found=[str(error)]
    print('2. Portrait quality sign-off:','NOT QUALIFIED' if found else 'PASS');problems+=['portrait-quality-results.csv: '+p for p in found]
    found,passed=check_cuts(folder/'physical-cut-log.csv',code,targets)
    print(f'3. Physical cut/weed log: {passed}/{sum(len(CASES[t]) for t in targets)} cases pass ->','NOT QUALIFIED' if found else 'PASS');problems+=found
    return {'schema':1,'versionCode':code,'versionName':info['versionName'],'commit':record.get('commit') or None,
            'apkSha256':record.get('apkSha256') or None,'claimedTargets':targets,'ready':not problems,'problems':problems}

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--dir',type=Path,default=root/'qualification');parser.add_argument('--json',type=Path)
    options=parser.parse_args();verdict=judge(options.dir)
    if options.json:options.json.write_text(json.dumps(verdict,indent=2)+'\n',encoding='utf-8')
    if verdict['problems']:
        print('\nNOT READY for cutter-compatibility claims:')
        for p in verdict['problems']:print(' -',p)
        return 2
    print('\nREADY for',' and '.join(verdict['claimedTargets'])+': physical evidence complete. Keep it with the release record.')
    return 0
if __name__=='__main__':sys.exit(main())
