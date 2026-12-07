from pathlib import Path
import re
import xml.etree.ElementTree as ET
p = Path(__file__).resolve().parents[1]
m = p / 'app/src/main'
ns = '{http://schemas.android.com/apk/res/android}'
manifest = ET.parse(m / 'AndroidManifest.xml').getroot()
receivers = {x.attrib[ns+'name'] for x in manifest.findall('application/receiver')}
for name in ['session.SessionReceiver','widget.WorkClockWidget','widget.WorkReminderWidget','widget.WorkCompactWidget']:
    assert '.'+name in receivers, name
session = next(x for x in manifest.findall('application/receiver') if x.attrib[ns+'name']=='.session.SessionReceiver')
assert session.attrib[ns+'exported'] == 'false'
allowed = {'LinearLayout', 'TextView', 'Button', 'Chronometer', 'TextClock'}
ids = set()
for f in (m/'res/layout').glob('widget_work*.xml'):
    for node in ET.parse(f).iter():
        assert node.tag in allowed, (f,node.tag)
        if ns+'id' in node.attrib: ids.add(node.attrib[ns+'id'].split('/')[-1])
source=(m/'java/ru/zdorovayaposadka/widget/SessionWidgets.kt').read_text()
for name in re.findall(r'R.id.([a-z_]+)',source): assert name in ids, name
for f in (m/'res/xml').glob('widget_work_*.xml'):
    root=ET.parse(f).getroot()
    for key in ['initialLayout','previewLayout']:
        name=root.attrib[ns+key].split('/')[-1]; assert (m/'res/layout'/f'{name}.xml').exists()
tests=(p/'app/src/test/java/ru/zdorovayaposadka/session/SessionStateTest.kt').read_text()
assert tests.count('@Test') == 17
print('PASS: widget receivers, supported RemoteViews classes, layout/id references and 17 declared tests checked.')
print('Structural check only. Kotlin tests have NOT been executed by this script.')
