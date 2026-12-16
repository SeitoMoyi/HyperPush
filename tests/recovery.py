"""Exercise the exact recovery script in a disposable, non-Android fixture."""
import os
from pathlib import Path
import subprocess
import tempfile

script = Path("assets/refresh.sh").read_text()
for scenario in ["ok", "missing", "compare_error", "remove_error", "link"]:
    with tempfile.TemporaryDirectory() as temp:
        root = Path(temp)
        base = root / "app"
        (base/"shared_prefs").mkdir(parents=True)
        (base/"no_backup").mkdir()
        files = [base/"shared_prefs/com.google.android.gms.appid.xml",
                 base/"no_backup/com.google.InstanceId.properties",
                 base/"no_backup/com.google.android.gms.appid-no-backup"]
        for i, f in enumerate(files):
            f.write_text(str(i))
        sentinel = base/"untouched"
        sentinel.write_text("unrelated")
        if scenario == "missing": files.pop().unlink()
        if scenario == "link":
            files.pop().unlink()
            (base/"no_backup/com.google.android.gms.appid-no-backup").symlink_to(sentinel)
        prefix = """
id(){ echo 0; }
am(){ if [ "$1" = get-current-user ]; then echo 0; fi; }
pm(){ echo package:fixture; }
restorecon(){ :; }
"""
        if scenario == "compare_error": prefix += 'cmp(){ return 1; }\n'
        if scenario == "remove_error":
            prefix += 'rm(){ case "$1" in no_backup/*) return 1;; *) command rm "$1";; esac; }\n'
        local = script.replace("/data/user/0/com.tencent.mm",str(base)).replace("/data/local/",temp+"/")
        assert "/data/" not in local
        result = subprocess.run(["sh","-c",prefix+local], cwd=temp, capture_output=True)
        assert (result.returncode==0)==(scenario=="ok"), (scenario,result)
        assert sentinel.read_text()=="unrelated"
        for i,f in enumerate(files):
            if scenario=="ok":
                assert not f.exists()
                assert next(root.glob("hyperpush.*/"+f.name)).read_text()==str(i)
            else:
                assert f.read_text()==str(i), scenario
        print(scenario, "passed")
