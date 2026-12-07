from pathlib import Path
import json
p=Path(__file__).resolve().parents[1]
k=p/'app/src/main/java/ru/zdorovayaposadka'
r=p/'app/src/main/res/drawable-nodpi'
a=json.loads((p/'docs/alina-assets.json').read_text())
for name in set(a['exerciseArtwork'].values()) | set(a['anatomyIllustrations']):
    data=(r/(name+'.webp')).read_bytes(); assert data[:4]==b'RIFF' and data[8:12]==b'WEBP'
s=(k/'ui/AlinaMotion.kt').read_text()
assert 'withFrameNanos' in s and 'motionIsReduced' in s
assert 'Button(' not in s and 'Slider(' not in s
for name in a['animatedExercises']: assert '"'+name+'"' in s
assert 'rig_stand_body' in s and 'rig_seat_head' in s
assert 'completeOnboarding' in (k/'data/HealthyRepository.kt').read_text()
m=(k/'MainActivity.kt').read_text()
assert m.index('if (!prefs.onboardingComplete)') < m.index('LaunchedEffect(pendingRoute)')
for route in ['spine-school','atlas-details','onboarding']: assert 'composable("'+route+'")' in m
w=(k/'ui/GuidedWorkout.kt').read_text()
assert '15_000L' in w and 'active = running && visible' in w
assert 'if (!visible) running = false' in w
print('PASS: Alina assets, automatic-loop integration, onboarding gate and workout-flow wiring checked.')
print('Structural assertions only; not an Android compile or device test.')
