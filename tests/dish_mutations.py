"""Corrupt one pricing behavior at a time in temporary copies."""
import subprocess, sys, tempfile
from pathlib import Path
root = Path(__file__).resolve().parents[1]
src = root / 'src/ph/tapat/pos'
jar = str(Path(sys.argv[1]).resolve(strict=True))
cases = [
    ('Book', 'put("dishMarkup",markup)', 'put("dishMarkup",25)', 'DishRatesTest', 'Recipe-only settings lost'),
    ('Book', 'put("dishStep",step)', 'put("dishStep",100)', 'DishRatesTest', 'Recipe-only settings lost'),
    ('Pricing', 'percent <= 500', 'percent <= 501', 'PricingCheck', 'Accepted bad markup 501'),
    ('Pricing', 'valueOf(profit(price)).movePointRight(2)', 'valueOf(profit(price)).movePointRight(1)', 'PricingCheck', 'actual rounded markup'),
]
for name,old,new,target,expected in cases:
    with tempfile.TemporaryDirectory() as temp:
        trial = Path(temp)/(name+'.java')
        text = (src/trial.name).read_text()
        assert text.count(old)==1
        trial.write_text(text.replace(old,new))
        sources = [trial if item==name else src/(item+'.java') for item in ('Book','Vault','Pricing')]
        subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-cp',jar,'-d',temp,*sources,root/'tests'/(target+'.java')],check=True)
        run = subprocess.run(['java','-cp',temp+':'+jar,'ph.tapat.pos.'+target],capture_output=True,text=True)
        assert run.returncode and 'java.lang.AssertionError: '+expected in run.stderr,run.stderr
        print('Detected',new,'via',expected,flush=True)
print('All four pricing mutations detected.')
