"""Compile independent temporary defects. Require the intended failed assertion."""
import sys, subprocess, tempfile
from pathlib import Path
root=Path(__file__).resolve().parents[1]
src=root/'src/ph/tapat/pos'
cp=str(Path(sys.argv[1]).resolve())+':'+str(root/'lib/core.jar')
tests=[('cash+digital-total','cash+digital-total+1','Test 10'),('total-cash-digital','total-cash','Test 19'),('s.sales+=n','s.sales+=n+10','Test 12'),('lot.getLong("left")+part.getLong("qty")','lot.getLong("left")','Test 17')]
with tempfile.TemporaryDirectory() as d:
 folder=Path(d)
 original=(src/'Book.java').read_text()
 for old,new,signal in tests:
  assert original.count(old)==1
  trial=folder/'Book.java'
  trial.write_text(original.replace(old,new))
  subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-cp',cp,'-d',d,trial,src/'Vault.java',root/'tests/Check.java'],check=True)
  r=subprocess.run(['java','-cp',d+':'+cp,'ph.tapat.pos.Check'],capture_output=True,text=True)
  print(old,'->',new,r.stderr.splitlines()[:1],flush=True)
  assert r.returncode and 'AssertionError' in r.stderr and signal+'\n' in r.stderr
 print('All seeded defects detected')
