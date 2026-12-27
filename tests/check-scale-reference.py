#!/usr/bin/env python3
"""Parse the emitted scale reference files without the app's own code and compare them with the approved targets.

Usage: python3 tests/check-scale-reference.py scale-reference-v1.svg scale-reference-v1.dxf
"""
import importlib.util, re, sys
import xml.etree.ElementTree as ET
from pathlib import Path
spec=importlib.util.spec_from_file_location('q',Path(__file__).resolve().parent/'qualify-cutter-import.py')
q=importlib.util.module_from_spec(spec);spec.loader.exec_module(q)

def svg_boxes(path):
    top=ET.parse(path).getroot();w,h=(re.fullmatch(r'([0-9.]+)mm',top.get(k)).group(1) for k in ('width','height'))
    assert [float(v) for v in top.get('viewBox').split()]==[0,0,float(w),float(h)],'SVG units are not millimeters'
    return [tuple(float(r.get(k)) for k in ('x','y','width','height')) for r in top.iter('{http://www.w3.org/2000/svg}rect')]
def dxf_boxes(path):
    lines=Path(path).read_text(encoding='ascii').splitlines();pairs=[(lines[i].strip(),lines[i+1].strip()) for i in range(0,len(lines)-1,2)]
    at=pairs.index(('9','$INSUNITS'));assert pairs[at+1]==('70','4'),'DXF units are not millimeters'
    boxes=[];points=None;inside=header=False;x=None
    def close():
        if points:
            xs,ys=zip(*points);boxes.append((min(xs),min(ys),max(xs)-min(xs),max(ys)-min(ys)))
    for code,value in pairs:
        if code=='2' and value=='ENTITIES':inside=True
        if not inside:continue
        if code=='0':
            header=value=='POLYLINE' # its own 10/20 pair is a placeholder; the VERTEX records hold the shape
            if value in ('POLYLINE','LWPOLYLINE','ENDSEC'):close();points=[]
            if value=='ENDSEC':break
        elif code=='10':x=float(value)
        elif code=='20' and points is not None and not header:points.append((x,float(value)))
    return boxes
for kind,boxes in (('svg',svg_boxes(sys.argv[1])),('dxf',dxf_boxes(sys.argv[2]))):
    near=lambda a,b:abs(a-b)<0.001
    assert len(boxes)==5,(kind,boxes)
    boxes.sort(key=lambda b:b[2]);marks,square=boxes[:4],boxes[4]
    want=lambda name:q.CANONICAL[f'{kind}_{name}']
    assert near(square[2],want('reference_square')) and near(square[3],want('reference_square')),(kind,square)
    assert all(near(m[2],6) and near(m[3],6) for m in marks),(kind,marks)
    xs=sorted(m[0] for m in marks);ys=sorted(m[1] for m in marks)
    assert near(xs[0],xs[1]) and near(xs[2],xs[3]) and near(xs[3]-xs[0],want('horizontal_registration')),(kind,xs)
    assert near(ys[0],ys[1]) and near(ys[2],ys[3]) and near(ys[3]-ys[0],want('vertical_registration')),(kind,ys)
    assert xs[3]-xs[0]+6<=279.4 and ys[3]-ys[0]+6<=279.4,'larger than the 11 x 11 in sheet limit'
print('PASS scale reference: SVG and DXF squares and mark distances match the approved targets')
