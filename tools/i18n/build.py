import importlib.util
out={}
for n in ['ui','data','lib','extra']:
    spec=importlib.util.spec_from_file_location(n,f'/root/mushin/tools/i18n/{n}.py');m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
    for k,v in m.T.items(): out[k.replace('\\n','\n')]=v.replace('\\n','\n')
with open('/root/mushin/app/src/main/assets/en.tsv','w') as f:
    for k,v in out.items(): f.write(k.replace('\n','\\n')+'\t'+v.replace('\n','\\n')+'\n')
print(len(out))
