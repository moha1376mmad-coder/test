"""Apply the auditable AutoLink UI overlay to the pinned GPL Fermata tree."""
from pathlib import Path
import shutil, sys, re

root = Path(sys.argv[1]).resolve()
here = Path(__file__).resolve().parent
proj = root / "fermata"
auto = proj / "src/auto"
main = proj / "src/main"
assert (auto / "java/me/aap/fermata/auto/LauncherActivity.java").is_file()
shutil.copyfile(here / "LauncherActivity.java", auto / "java/me/aap/fermata/auto/LauncherActivity.java")
shutil.copyfile(here / "HubMediaActivity.java", auto / "java/me/aap/fermata/auto/HubMediaActivity.java")
icon = main / "res/drawable/autolink_brand.xml"
shutil.copyfile(here.parent / "app/src/main/res/drawable/ic_autolink.xml", icon)

def replace_exact(path, old, new):
    value = path.read_text(encoding="utf-8")
    if value.count(old) != 1:
        raise RuntimeError(f"Unexpected source for {path}: {old!r}")
    path.write_text(value.replace(old, new), encoding="utf-8")

am = auto / "AndroidManifest.xml"
replace_exact(am, '<application android:icon="@drawable/launcher">', '<application android:icon="@drawable/autolink_brand">')
replace_exact(am, 'android:icon="@drawable/mirror"\n            android:label="@string/mirror_service_name"', 'android:icon="@drawable/autolink_brand"\n            android:label="AutoLink Mirror"')
# The launcher becomes the phone app's entry point. Keep the media Activity for engine settings.
old = am.read_text(encoding="utf-8")
pat = r'(<activity\s+android:name="me\.aap\.fermata\.auto\.LauncherActivity"[\s\S]*?android:launchMode="singleInstance")\s*/>'
new, count = re.subn(pat, r'\1>\n            <intent-filter>\n                <action android:name="android.intent.action.MAIN" />\n                <category android:name="android.intent.category.LAUNCHER" />\n            </intent-filter>\n        </activity>', old, count=1)
if count != 1:
    raise RuntimeError("Launcher declaration not found")
# Use the regular projection mode. Do not register the optional navigation-template fullscreen service.
pattern = r'\s*<service\s+android:name="me\.aap\.fermata\.auto\.MirrorServiceFS"[\s\S]*?</service>'
new, count = re.subn(pattern, "", new, count=1)
if count != 1:
    raise RuntimeError("Expected fullscreen service not found")
assert new.count("</application>") == 1
new = new.replace("</application>", '    <activity android:name="me.aap.fermata.auto.HubMediaActivity" android:exported="false" android:configChanges="orientation|screenSize|keyboardHidden" />\n    </application>')
am.write_text(new, encoding="utf-8")

mm = main / "AndroidManifest.xml"
replace_exact(mm, '<category android:name="android.intent.category.LAUNCHER" />', '<!-- The Android Auto flavor exposes AutoLink Launcher as the phone entry point. -->')
replace_exact(mm, 'android:icon="@drawable/launcher"', 'android:icon="@drawable/autolink_brand"')
print("AutoLink mirror integration overlay applied.")
