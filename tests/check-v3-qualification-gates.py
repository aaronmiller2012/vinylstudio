#!/usr/bin/env python3
"""Adversarial tests of the qualification checkers, using synthetic records only.

Never reads or writes the operator's working forms, so the result is the same whether those are blank or filled.
"""
import csv, json, subprocess, sys, tempfile
from pathlib import Path
root=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(root/'tests'))
from importlib.util import module_from_spec, spec_from_file_location
spec=spec_from_file_location('status',root/'tests/check-qualification-status.py');status=module_from_spec(spec);spec.loader.exec_module(status)
CODE=json.loads((root/'tests/release-info.json').read_text())['versionCode']

def fixture():
    measured=[dict(check=k,expected_mm=str(v),observed_mm=str(v),cutter_software='SYNTHETIC',device='SYNTHETIC',app_build=str(CODE),notes='')
              for k,v in status.imports.CANONICAL.items()]
    portraits=[dict(family=f,width_in=str(s),layers='8',photo_id='synthetic',palette_id='synthetic',snip_id='synthetic',
                    baseline_version=str(CODE-1),candidate_version=str(CODE),baseline_feature_score='3.5',candidate_feature_score='4.0',
                    continuity_pass='PASS',swatch_pass='PASS',min_cut_pass='PASS',operator='synthetic',notes='')
               for f in status.portraits.FAMILIES for s in status.portraits.SIZES]
    cuts=[dict(cutter=c,style=s,width_in=str(w),layers=str(n),attempt='1',sheets_cut=str(n),cut_clean='PASS',weed_clean='PASS',
               registration_offset_mm='0.5',app_build=str(CODE),date='2026-01-02',notes='',**{k:'synthetic' for k in status.FILLED})
          for c,cases in status.CASES.items() for s,w,n in cases]
    record=dict(versionCode=CODE,commit='a'*40,apkSha256='b'*64,claimedTargets=['Cricut','Silhouette'])
    return dict(measured=measured,portraits=portraits,cuts=cuts,record=record)
FILES=dict(measured='cutter-measurements.csv',portraits='portrait-quality-results.csv',cuts='physical-cut-log.csv')

def run(data):
    with tempfile.TemporaryDirectory() as t:
        folder=Path(t)
        for key,name in FILES.items():
            with (folder/name).open('w',newline='',encoding='utf8') as stream:
                w=csv.DictWriter(stream,fieldnames=list(fixture()[key][0]));w.writeheader();w.writerows(data[key])
        (folder/'release-record.json').write_text(json.dumps(data['record']))
        r=subprocess.run([sys.executable,str(root/'tests/check-qualification-status.py'),'--dir',t,'--json',str(folder/'v.json')],capture_output=True,text=True)
        return r,json.loads((folder/'v.json').read_text()) if (folder/'v.json').exists() else None
count=0
def expect(ok,what,change):
    global count;count+=1
    data=fixture();change(data);r,v=run(data)
    assert (r.returncode==0)==ok and r.returncode in (0,2) and v is not None and v['ready']==ok,(what,r.stdout,r.stderr)
def cell(form,row,**values):return lambda d:d[form][row].update(values)

expect(True,'complete records',lambda d:None)
expect(True,'zero offset',cell('cuts',0,registration_offset_mm='0'))
def blank(d):
    for form,keep in (('measured',('check','expected_mm')),('portraits',('family','width_in','layers')),('cuts',('cutter','style','width_in','layers','attempt'))):
        for row in d[form]:
            for k in row:
                if k not in keep:row[k]=''
expect(False,'blank forms',blank)
for bad in ('nan','NaN','inf','-0.1','0.51','','x'):expect(False,'offset '+bad,cell('cuts',0,registration_offset_mm=bad))
for bad in ('0','','7','9','8.5','nan'):expect(False,'sheets_cut '+bad,cell('cuts',0,sheets_cut=bad))
for key in ('cut_clean','weed_clean'):
    for bad in ('FAIL',''):expect(False,key+bad,cell('cuts',0,**{key:bad}))
for key in status.FILLED:expect(False,'blank '+key,cell('cuts',0,**{key:' '}))
for bad in ('','552',str(CODE-1)):
    expect(False,'cut with build '+bad,cell('cuts',0,app_build=bad))
    expect(False,'measured with build '+bad,cell('measured',0,app_build=bad))
expect(False,'old portrait comparison',lambda d:[r.update(baseline_version='552',candidate_version='553') for r in d['portraits']])
expect(False,'baseline newer than candidate',lambda d:[r.update(baseline_version=str(CODE+1)) for r in d['portraits']])
for bad in ('','yesterday','2999-01-01'):expect(False,'date '+bad,cell('cuts',0,date=bad))
for bad in ('nan','0','7'):expect(False,'width '+bad,cell('cuts',0,width_in=bad))
expect(False,'layers changed with sheets',cell('cuts',0,layers='1',sheets_cut='1'))
expect(False,'one row per cutter',lambda d:d.update(cuts=[d['cuts'][0],d['cuts'][-1]]))
expect(False,'no rows',lambda d:d.update(cuts=[]))
for i in range(len(fixture()['cuts'])):expect(False,f'case {i} missing',lambda d:d['cuts'].pop(i))
expect(False,'duplicate attempt',lambda d:d['cuts'].append(dict(d['cuts'][0])))
expect(True,'failed attempt kept, then passed',lambda d:(d['cuts'][0].update(cut_clean='FAIL'),d['cuts'].append(dict(d['cuts'][0],attempt='2',cut_clean='PASS'))))
expect(False,'passed, then failed',lambda d:d['cuts'].append(dict(d['cuts'][0],attempt='2',weed_clean='FAIL')))
for key,bad in (('versionCode',CODE-1),('versionCode',None),('commit',''),('apkSha256','b'*63),('claimedTargets',[]),('claimedTargets',['Brother']),('claimedTargets','Cricut')):
    expect(False,f'record {key} {bad}',lambda d:d['record'].update({key:bad}))
def cricut_only(d):
    d['record']['claimedTargets']=['Cricut']
    d['cuts']=[r for r in d['cuts'] if r['cutter']=='Cricut']
    for r in d['measured']:
        if r['check'].startswith('dxf_'):r.update(observed_mm='',device='')
expect(True,'Cricut claimed alone',cricut_only)
expect(False,'Silhouette claimed without its cuts',lambda d:(cricut_only(d),d['record'].update(claimedTargets=['Cricut','Silhouette'])))
for field,bad in (('observed_mm','27.0'),('observed_mm','nan'),('observed_mm',''),('device','')):expect(False,'measured '+field+bad,cell('measured',0,**{field:bad}))
expect(False,'nominal target altered to match',cell('measured',0,expected_mm='26.5',observed_mm='26.5'))
expect(False,'measurement missing',lambda d:d['measured'].pop(0))
for field,bad in (('photo_id','other'),('palette_id','other'),('snip_id','other'),('layers','7'),('min_cut_pass','FAIL'),('candidate_feature_score','nan'),('candidate_feature_score','3.4')):
    expect(False,'portrait '+field+bad,cell('portraits',3,**{field:bad}))
expect(False,'portrait case missing',lambda d:d['portraits'].pop())
print(f'PASS qualification checkers: {count} synthetic records; stale, blank, duplicate, missing, non-finite and zero-sheet evidence is refused')
