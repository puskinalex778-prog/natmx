#!/usr/bin/env python3
"""Offline source/asset checks. Not a replacement for Godot compilation or device QA."""
from pathlib import Path
import configparser
import json
import re

ROOT = Path(__file__).resolve().parents[1]
PROJECT = ROOT / 'project'
errors = []
checks = 0

def check(condition, message):
    global checks
    checks += 1
    if not condition:
        errors.append(message)


def scan_gd(path):
    """Check balanced delimiters outside comments/strings and resource references."""
    text = path.read_text(encoding='utf-8')
    stack = []
    quote = None
    escaped = False
    comment = False
    line = 1
    pairs = {')': '(', ']': '[', '}': '{'}
    for c in text:
        if c == '\n':
            line += 1
            comment = False
        if comment:
            continue
        if quote:
            if escaped:
                escaped = False
            elif c == '\\':
                escaped = True
            elif c == quote:
                quote = None
            continue
        if c == '#':
            comment = True
        elif c in ('"', "'"):
            quote = c
        elif c in '([{':
            stack.append((c, line))
        elif c in ')]}':
            if not stack or stack[-1][0] != pairs[c]:
                errors.append(f'{path.relative_to(ROOT)}:{line}: unbalanced delimiter {c}')
            else:
                stack.pop()
    check(not stack and quote is None, f'{path.name}: unterminated delimiter/string')
    for resource in re.findall(r'(?:load|preload)\("res://([^"\n]+)"\)', text):
        check((PROJECT/resource).is_file(), f'Missing resource: {resource}')
    for i, line_text in enumerate(text.splitlines(), 1):
        if line_text.strip() and not line_text.lstrip().startswith('#'):
            indent = line_text[:len(line_text)-len(line_text.lstrip())]
            check(' ' not in indent, f'{path.name}:{i}: mixed indentation')


def main():
    for path in sorted(PROJECT.rglob('*.gd')):
        scan_gd(path)
    ids = re.findall(r'"id":\s*"([^"\n]+)"', (PROJECT/'scripts/core/achievements.gd').read_text())
    check(len(ids) == 36 and len(set(ids)) == 36, 'Achievement catalogue: expected 36 unique IDs')
    names = ['star','gem','compass','lantern','book','globe','rocket','rainbow','trophy','heart_gear','owl','crown']
    for name in names:
        data = (PROJECT/f'assets/art/rewards/{name}.png').read_bytes()
        check(data[:8] == b'\x89PNG\r\n\x1a\n', f'Invalid reward PNG: {name}')
    found = []
    task_count = 0
    for path in sorted((PROJECT/'data/content').glob('*.json')):
        bank = json.loads(path.read_text())
        for tasks in bank['topics'].values():
            task_count += len(tasks)
            for t in tasks:
                if t.get('prompt') == 'Найди ошибку в счёте.':
                    found.append(t)
    check(len(found) == 1, 'Expected one counting regression task')
    if found:
        t = found[0]
        fixed = t['tokens'].copy()
        fixed[t['wrong']] = t['answer']
        check(fixed == ['14','15','16','17'], 'Counting task must produce consecutive sequence')
        check(t.get('highlight_context') == [2,3], 'Counting task highlights 16 and 17')
    check(task_count == 5839, 'Content task count unexpectedly changed')
    drag = (PROJECT/'scripts/ui/drag_helper.gd').read_text()
    check('_ghost = Control.new()' in drag and '_drag_card.duplicate(0)' in drag, 'Ghost must duplicate original appearance')
    check('_ghost.scale = Vector2.ONE' in drag and '_ghost.rotation =' not in drag, 'Ghost must not resize/rotate')
    workflow = (ROOT/'.github/workflows/android.yml').read_text()
    check('{{https:' not in workflow and '|| true' not in workflow, 'Malformed URL or ignored CI error')
    check('regression_v9.tscn' in workflow, 'CI regression suite missing')
    check('apksigner' in workflow, 'CI APK signing verification missing')
    preset = configparser.ConfigParser(interpolation=None)
    preset.read(PROJECT/'export_presets.cfg')
    check(preset['preset.0.options']['version/code'] == '6', 'Wrong Android version code')
    boot = (PROJECT/'scripts/screens/boot_screen.gd').read_text()
    settings = (PROJECT/'project.godot').read_text()
    check('scenes/boot.tscn' in settings and 'config/icon="res://icon.png"' in settings, 'Boot scene/icon not configured')
    check('load_threaded_get_status' in boot and 'Content._ensure_bank' in boot, 'Loading must reflect real work')
    check('_ready_to_enter' in boot and '_main == null' in boot, 'Missing boot completion guard')
    check((PROJECT/'icon.png').read_bytes().startswith(b'\x89PNG'), 'Launcher PNG missing')
    audio = (PROJECT/'scripts/core/audio_manager.gd').read_text()
    check('_music_fade.kill()' in audio and 'func music_subject' in audio, 'Music switching guards missing')
    hashes = set()
    import hashlib
    for subject in ['math','rus','world','eng','read']:
        data = (PROJECT/f'assets/audio/music/island_{subject}.ogg').read_bytes()
        check(data.startswith(b'OggS'), f'OGG missing: {subject}')
        hashes.add(hashlib.sha256(data).hexdigest())
    check(len(hashes) == 5, 'Island music files must differ')
    tracks = json.loads((ROOT/'docs/music-v10.json').read_text())['tracks']
    check(len(tracks) == 8, 'Expected eight original themes')
    check(all(t['duration_seconds'] > 30 and t['channels'] == 2 and t['peak_dbfs'] < -1 for t in tracks), 'Audio format/level check failed')
    result = {'status': 'passed' if not errors else 'failed', 'checks': checks,
              'errors': errors, 'task_count': task_count, 'reward_images': len(names),
              'achievement_count': len(ids),
              'scope': 'Offline structural checks only; Godot runtime and APK export run in GitHub Actions.'}
    (ROOT/'docs/package_check.json').write_text(json.dumps(result, ensure_ascii=False, indent=2)+'\n')
    print(json.dumps(result, ensure_ascii=False, indent=2))
    raise SystemExit(1 if errors else 0)

if __name__ == '__main__':
    main()
