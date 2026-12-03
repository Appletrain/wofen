import glob, os, hashlib, shutil, time, sys, zipfile

ROOT = r"D:\MOD文件夹\我的世界\列车mod\残月列车源文件\Wofen"
MODS = r"D:\我的世界启动器\列车4.0\.minecraft\versions\残月4.0\mods"
TARGET = "wofen-1.0.0.jar"

libs = [f for f in glob.glob(os.path.join(ROOT, "build", "libs", "*.jar"))
        if "sources" not in os.path.basename(f) and "dev" not in os.path.basename(f)]
if not libs:
    sys.exit("没有产物")
libs.sort(key=os.path.getmtime)
src = libs[-1]
data = open(src, "rb").read()
md5 = hashlib.md5(data).hexdigest()
z = zipfile.ZipFile(src)
names = z.namelist()
dirty = [n for n in names if ".bak" in n or n.endswith("~")]
print("取包", os.path.basename(src), len(data), "条目", len(names), "污染", len(dirty))
if dirty:
    print("污染文件", dirty[:5])
print("md5", md5)

dst = os.path.join(MODS, TARGET)
if os.path.exists(dst):
    bak = dst + ".bak-" + time.strftime("%Y%m%d-%H%M%S")
    shutil.copy2(dst, bak)
    print("备份", os.path.basename(bak))
shutil.copy2(src, dst)
same = hashlib.md5(open(dst, "rb").read()).hexdigest() == md5
print("部署后一致", same)
