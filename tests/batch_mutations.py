"""Each isolated copy should fail the matching correction check."""
from pathlib import Path
import subprocess, sys, tempfile
root = Path(__file__).resolve().parents[1]
src = root / 'src/ph/tapat/pos'
jar = str(Path(sys.argv[1]).resolve(strict=True))
cases = [
 ('restore?lot.getLong("qty"):0L','lot.getLong("qty")','draft cost'),
 ('e.put("void",true).put("voidDate",today()).put("reason","draft"', 'e.put("void",false).put("voidDate",today()).put("reason","draft"', 'draft cost'),
 ('reserved(-1)[id]==0','true','unsafe edit accepted'),
 ('old.isEmpty()&&untouched(lot)','old.isEmpty()','unsafe edit accepted'),
]
for old,new,expected in cases:
 with tempfile.TemporaryDirectory() as d:
  trial=Path(d)/'Book.java'
  original=(src/'Book.java').read_text()
  assert original.count(old)==1
  trial.write_text(original.replace(old,new))
  subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-cp',jar,'-d',d,trial,root/'tests/BatchCheck.java'],check=True)
  run=subprocess.run(['java','-cp',d+':'+jar,'ph.tapat.pos.BatchCheck'],capture_output=True,text=True)
  assert run.returncode and 'java.lang.AssertionError: '+expected in run.stderr,run.stderr
  print('Detected change to',old,'via',expected,flush=True)
print('All four batch mutations detected.')
