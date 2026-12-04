from release_version import at_least
from pathlib import Path
import json
root=Path('app/src/main/java/com/halftonestudio')
engine=(root/'MultilayerStencilEngine.java').read_text()
mesh=(root/'SharedStencilBoundaries.java').read_text()
preview=(root/'SpecialtyVectorCache.java').read_text()
meta=json.loads(Path('tests/release-info.json').read_text())
assert 'SharedStencilBoundaries.create(' in engine
# 585 (B2): the shared cut/visible paths are emitted by emitShared(), which the smoothing repair
# re-runs after pinning, so the traced loops are held per sheet (cutLoops[i] / topLoops[i]).
assert 'mesh.path(cut.loops)' in engine or 'mesh.path(cutLoops[i].loops)' in engine
assert 'mesh.path(top.loops)' in engine or 'mesh.path(topLoops[i].loops)' in engine
assert 'sharedVisible=visible' in engine
assert 'r.cutPathData(i)' in preview and 'r.visiblePathData(i)' in preview
assert 'cubicTo' in preview
assert 'smoothedVertexCount()' in mesh
assert at_least(meta['version'], '2.54.0') and  meta['versionCode'] >= 318
assert meta['versionName'] in Path('app/build.gradle').read_text()
assert meta['gate'] in Path('BUILD_ON_NAS.sh').read_text()
assert meta['apk'] in Path('BUILD_ON_NAS.sh').read_text()
assert meta['gate'] in Path('BUILD_ON_NAS.sh').read_text()
assert 'quickPill(caption,(View v)->click.run(),active)' in (root/'StudioActivity.java').read_text()
print('PASS v2.54.6 shared visible/cut paths, cubic preview/export, metadata, Projects callback')
