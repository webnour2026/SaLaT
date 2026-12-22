"""AppGallery : ajoute Huawei Push Kit au projet Bubblewrap (dossier racine passé en argument, ex. « . » dans app/).
Lit agconnect-services.json dans la variable d'environnement HMS_JSON (secret GitHub HMS_AGCONNECT_JSON)."""
import json, os, pathlib, re, sys

root = pathlib.Path(sys.argv[1])
mod = root / 'app'
HMS_REPO = "maven { url 'https://developer.huawei.com/repo/' }"
PUSH = "implementation 'com.huawei.hms:push:6.11.0.300'"

# 1. fichier de configuration AppGallery Connect, lu à l'exécution depuis les assets
cfg = json.loads(os.environ['HMS_JSON'])
app_id = str(cfg.get('client', {}).get('app_id') or cfg.get('app_info', {}).get('app_id') or '')
assert re.fullmatch(r'\d{6,20}', app_id), "agconnect-services.json : app_id introuvable"
pkg = cfg.get('client', {}).get('package_name')
assert pkg in (None, 'io.github.webnour2026.salat'), f"agconnect-services.json : paquet {pkg} (attendu io.github.webnour2026.salat)"
assets = mod / 'src/main/assets'
assets.mkdir(parents=True, exist_ok=True)
(assets / 'agconnect-services.json').write_text(json.dumps(cfg), encoding='utf-8')
print('agconnect-services.json écrit, app_id', app_id)

# 2. dépôt Maven de Huawei partout où les dépôts sont déclarés
for name in ('build.gradle', 'settings.gradle', 'build.gradle.kts', 'settings.gradle.kts'):
    f = root / name
    if not f.exists(): continue
    s = f.read_text(encoding='utf-8')
    if 'developer.huawei.com/repo' in s: continue
    n = s.count('mavenCentral()')
    s = s.replace('mavenCentral()', 'mavenCentral()\n        ' + HMS_REPO)
    f.write_text(s, encoding='utf-8')
    print(name, ': dépôt Huawei ajouté', n, 'fois')

# 3. bibliothèque Push Kit
g = mod / 'build.gradle'
s = g.read_text(encoding='utf-8')
if 'com.huawei.hms:push' not in s:
    s = re.sub(r'(dependencies\s*\{)', r'\1\n    ' + PUSH, s, count=1)
    g.write_text(s, encoding='utf-8')
print([l.strip() for l in s.splitlines() if 'implementation' in l])

# 4. règles R8 recommandées par Huawei
pr = mod / 'proguard-rules.pro'
rules = '\n# Huawei Push Kit\n-ignorewarnings\n-keepattributes *Annotation*\n-keepattributes Exceptions\n-keepattributes InnerClasses\n' \
        '-keepattributes Signature\n-keep class com.hianalytics.android.**{*;}\n-keep class com.huawei.updatesdk.**{*;}\n' \
        '-keep class com.huawei.hms.**{*;}\n-keep class io.github.webnour2026.salat.SalatHmsService{*;}\n'
old = pr.read_text(encoding='utf-8') if pr.exists() else ''
if 'Huawei Push Kit' not in old: pr.write_text(old + rules, encoding='utf-8')

# 5. manifeste : identifiant de l'appli Huawei + service de réception
m = mod / 'src/main/AndroidManifest.xml'
s = m.read_text(encoding='utf-8')
if 'SalatHmsService' not in s:
    comp = f'''
        <!-- Huawei Push Kit (AppGallery) -->
        <meta-data android:name="com.huawei.hms.client.appid" android:value="appid={app_id}"/>
        <service android:name="io.github.webnour2026.salat.SalatHmsService" android:exported="false">
            <intent-filter><action android:name="com.huawei.push.action.MESSAGING_EVENT"/></intent-filter>
        </service>
'''
    assert s.count('</application>') == 1
    s = s.replace('</application>', comp + '    </application>')
    m.write_text(s, encoding='utf-8')
print('manifeste : Push Kit déclaré')
