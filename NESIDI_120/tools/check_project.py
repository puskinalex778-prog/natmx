#!/usr/bin/env python3
"""Offline structural checks; these do not replace an Android build or device test."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
main = root / 'app/src/main'
resources = {}
for folder in (main / 'res').glob('drawable*'):
    for path in folder.iterdir():
        if not path.is_file():
            continue
        name = path.stem
        assert re.fullmatch(r'[a-z][a-z0-9_]*', name), path
        assert name not in resources, f'Duplicate drawable name: {name}'
        resources[name] = path
        assert path.stat().st_size > 0, path
        if path.suffix == '.webp':
            data = path.read_bytes()
            assert data[:4] == b'RIFF' and data[8:12] == b'WEBP', path

for path in main.rglob('*.xml'):
    ET.parse(path)

sources = list((main / 'java').rglob('*.kt'))
for path in sources:
    text = path.read_text(encoding='utf-8')
    assert '\ufffd' not in text, f'Broken encoding: {path}'
    for name in re.findall(r'R\.drawable\.([a-z0-9_]+)', text):
        assert name in resources, f'Missing drawable {name}: {path}'

catalog = (main / 'java/ru/zdorovayaposadka/data/Catalog.kt').read_text()
exercise_ids = re.findall(r'\bex\("([a-z_]+)"', catalog)
assert len(exercise_ids) == 12, exercise_ids
for exercise_id in exercise_ids:
    assert f'ex_{exercise_id}' in resources, exercise_id
for name in ['desk', 'break', 'neck', 'spine', 'disc', 'breathing', 'wrists', 'feet']:
    assert f'guide_{name}' in resources, name
for name in ['atlas_front', 'atlas_back', 'thoracic_front', 'thoracic_back', 'hero_stretch']:
    assert name in resources, name
for path in ['gradlew', 'gradlew.bat', 'gradle/wrapper/gradle-wrapper.jar', 'gradle/wrapper/gradle-wrapper.properties', '.github/workflows/android.yml']:
    assert (root / path).is_file(), path
assert '.keys' not in (root / 'app/build.gradle.kts').read_text()
print(f'PASS: {len(sources)} Kotlin files, {len(resources)} drawables, 12 exercise images, 8 guide images, XML and resource references checked.')
print('This is a structural check, not a successful APK build or device test.')
