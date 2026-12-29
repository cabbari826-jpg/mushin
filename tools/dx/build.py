"""Builds app/src/main/assets/dx.tsv from WHO release files (ICD-11 MMS 2024-01 simple tabulation en+ru, ICD-10/11 mapping).
Download into a folder and pass it: python3 build.py /tmp/icd   (folders en/, ru/, map/ as unzipped from icdcdn.who.int).
Columns: sys(11|10) code other ru en depth residual uri (ICD-11 only; the WHO licence asks to keep it)."""
import csv, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from ru10 import RU10, SYN

src = sys.argv[1]
def rows(p): return list(csv.DictReader(open(os.path.join(src, p), encoding='utf-8-sig'), delimiter='\t'))
en = {r['Code']: r for r in rows('en/SimpleTabulation-ICD-11-MMS-en.txt') if r['Code']}
ru = {r['Code']: r for r in rows('ru/SimpleTabulation-ICD-11-MMS-ru.txt') if r['Code']}
m11 = {r['icd11Code']: r['icd10Code'] for r in rows('map/11To10MapToOneCategory.txt') if r['icd11Code']}
m10 = {r['icd10Code']: (r['icd11Code'], r['icd10Title']) for r in rows('map/10To11MapToOneCategory.txt') if r['icd10Code'].startswith('F')}
OTHER = {'6A02': 'F84', '6D11.5': 'F60.3', '6A61': 'F31.8', '6A05': 'F90', '6A20': 'F20', '6B04': 'F40.1', '6B01': 'F41.0'}
EXTRA = {'8A05.00', '8A05', 'GA34.41'}

def clean(t): return t.strip().strip('"').lstrip('- ').strip()
def keep11(c, r): return r['ChapterNo'] == '06' or c.startswith('7A') or c.startswith('7B') or c in EXTRA

out = []
for c, r in en.items():
    if not keep11(c, r): continue
    other = m11.get(c, '')
    if '-' in other or not other.startswith('F'): other = ''
    other = OTHER.get(c, other)
    out.append(('11', c, other, clean(ru[c]['Title']) if c in ru else clean(r['Title']), clean(r['Title']), r['DepthInKind'], '1' if r['IsResidual'] == 'True' else '0', r['Linearization URI']))
for c, rus in RU10.items():
    c11, t_en = m10.get(c, ('', ''))
    if not t_en: print('no ICD-10 title for', c, file=sys.stderr)
    out.append(('10', c, c11 if c11 and not c11.endswith(('Z', 'Y')) else c11, rus, t_en, '1' if '.' not in c else '2', '0'))
codes11 = {o[1] for o in out if o[0] == '11'}
for k, v in SYN.items():
    if v not in codes11: print('synonym to unknown code', k, v, file=sys.stderr)
dst = os.path.join(os.path.dirname(__file__), '../../app/src/main/assets/dx.tsv')
with open(dst, 'w', encoding='utf-8') as f:
    f.write('# ICD-11 MMS 2024-01 (WHO, CC BY-ND 3.0 IGO) and ICD-10 (WHO) titles; ICD-10 Russian titles and synonyms written for Mushin\n')
    for o in out: f.write('\t'.join(o) + '\n')
    for k, v in SYN.items(): f.write('\t'.join(('syn', k, v, '', '', '', '')) + '\n')
print(len(out), 'entries,', len(SYN), 'synonyms')
