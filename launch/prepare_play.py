"""Prepare a separate offline project from an extracted Atlas 5.6.0 through 7.1.0 source release.

Usage: python3 prepare_play.py path/to/extracted/source path/to/new/project
Leaves the original GitHub app untouched. No keys, downloads or uploads.
"""
import re
import shutil
import sys
from pathlib import Path

def prepare(source, target):
    manifest = (source/'AndroidManifest.xml').read_text()
    if not re.search(r'android:versionName="(?:5\.[6-9]|6\.[01234]|7\.1)\.0"|android:versionName="7\.0\.[01]"',manifest):
        raise ValueError('Use the 5.6.0 through 7.1.0 source archive')
    if target.exists() or source in target.parents:
        raise ValueError('Choose a new output folder outside the source')
    target.mkdir(parents=True)
    for name in ['src','res','gradle','tools','tests']:
        shutil.copytree(source/name,target/name)
    for name in ['gradlew','gradlew.bat','settings.gradle','gradle.properties','ATLAS.md','ATLAS46.md','test.sh']:
        shutil.copy2(source/name,target/name)
    (target/'gradlew').chmod(0o755)
    # Package delivery and update checks belong to Google Play for this edition.
    manifest=re.sub(r'    <uses-permission[^>]+/>\n','',manifest)
    manifest=re.sub(r'    <provider.*?/>\n','',manifest,flags=re.S)
    assert 'REQUEST_INSTALL_PACKAGES' not in manifest and '<provider' not in manifest
    (target/'AndroidManifest.xml').write_text(manifest)
    for name in ['Updates.java','UpdateProvider.java','ReleaseInfo.java']:
        (target/'src'/name).unlink()
    (target/'tests'/'ReleaseChecks.java').unlink()
    test=target/'test.sh'
    test.write_text(''.join(line.replace(',ReleaseInfo,',',') for line in test.read_text().splitlines(True) if 'ReleaseChecks' not in line))
    main=target/'src/MainActivity.java'
    text=main.read_text().replace('updates.foreground();','')
    text=''.join(line for line in text.splitlines(True) if not any(x in line for x in ['Updates updates;', 'updates=new Updates', 'updates.startup()', 'updates.foreground()', 'updates::show']))
    text=text.replace('updates.io.shutdown();','')
    main.write_text(text)
    board=target/'src/Board.java'
    board.write_text(board.read_text().replace('"Updates",x+step*3,lo+182*d,a,44*d,owner.updates.ready?GREEN:EDGE,owner.updates::show','"Credits",x+step*3,lo+182*d,a,44*d,EDGE,()->owner.message("Map credits","Population groups and geography use GeoNames (CC BY 4.0), Natural Earth and U.S. Census data. Locations and routes were adapted for simulation.\\n\\nhttps://www.geonames.org/\\nhttps://creativecommons.org/licenses/by/4.0/")'))
    settings=target/'src/PreferencesPanel.java'
    if settings.exists():
        row='         .action("Updates","Check GitHub for signed releases",a.updates::show)'
        credits='         .action("Map credits","Geographic data sources",()->a.message("Map credits","Adapted from GeoNames (CC BY 4.0), Natural Earth and U.S. Census data. https://www.geonames.org/   https://creativecommons.org/licenses/by/4.0/"))'
        settings.write_text(settings.read_text().replace(row,credits))
    gradle=(source/'build.gradle').read_text()
    gradle=gradle.replace("signingConfigs.upload : signingConfigs.debug","signingConfigs.upload : null")
    gradle=gradle.replace("Without them, the debug key.","Without credentials the bundle is unsigned.")
    (target/'build.gradle').write_text(gradle)
    for file in (target/'src').glob('*.java'):
        assert all(s not in file.read_text() for s in ['updates.', 'UpdateProvider', 'ReleaseInfo', 'REQUEST_INSTALL_PACKAGES']),file
    print('Created',target)
if __name__=='__main__':
    if len(sys.argv)!=3:
        raise SystemExit(__doc__)
    prepare(*(Path(arg).resolve() for arg in sys.argv[1:]))
