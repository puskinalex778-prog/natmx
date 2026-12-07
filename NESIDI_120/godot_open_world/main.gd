extends Node3D

const WORLD_LIMIT := 900.0
const CHUNK := 90.0
const GOALS := [
	{"name":"Сигнал в тишине", "brief":"Доберись до радиовышки и восстанови связь.", "point":Vector3(160,0,-120), "type":"activate"},
	{"name":"Последний автобус", "brief":"Найди автобус и выведи людей к безопасному выходу.", "point":Vector3(-245,0,-175), "type":"rescue"},
	{"name":"Глухая зона", "brief":"Уничтожь три дрона у ретранслятора.", "point":Vector3(-330,0,295), "type":"fight"},
	{"name":"Ключ от ворот", "brief":"Отыщи запасной ключ в гаражах.", "point":Vector3(410,0,360), "type":"collect"},
	{"name":"Ну и дошли…", "brief":"Открой центральное убежище и доберись до входа.", "point":Vector3(35,0,550), "type":"activate"}
]
var player: Node3D
var camera: Camera3D
var marker: Node3D
var chunks := {}
var drones: Array = []
var particles: Array = []
var mission := 0
var health := 100.0
var stamina := 100.0
var ammo := 30
var medkits := 3
var score := 0
var cooldown := 0.0
var invincible := 0.0
var elapsed := 0.0
var running := false
var paused := true
var menu: Control
var hud: Control
var title_label: Label
var objective_label: Label
var status_label: Label
var hint_label: Label
var health_bar: ProgressBar
var stamina_bar: ProgressBar
var minimap: Control
var stick_origin := Vector2.ZERO
var stick_vector := Vector2.ZERO
var stick_id := -1
var shooting := false
var sprinting := false
var using_action := false
var rng := RandomNumberGenerator.new()
var sound: Dictionary = {}

func _ready() -> void:
	rng.seed = 43177
	_make_environment()
	_make_player()
	_make_ui()
	_load_save()
	_update_mission()
	_show_menu(true)
	for name in ["shot", "hit", "pickup", "alert", "complete", "click"]:
		var path := "res://audio/%s.ogg" % name
		if ResourceLoader.exists(path): sound[name] = load(path)

func _mat(color: Color, emission := false) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = color
	m.roughness = 0.83
	if emission:
		m.emission_enabled = true
		m.emission = color
		m.emission_energy_multiplier = 1.8
	return m

func _box(parent: Node3D, pos: Vector3, size: Vector3, color: Color, glow := false) -> MeshInstance3D:
	var node := MeshInstance3D.new()
	var mesh := BoxMesh.new()
	mesh.size = size
	node.mesh = mesh
	node.material_override = _mat(color, glow)
	node.position = pos
	parent.add_child(node)
	return node

func _make_environment() -> void:
	var world := WorldEnvironment.new()
	var env := Environment.new()
	env.background_mode = Environment.BG_COLOR
	env.background_color = Color("829dac")
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = Color("c2c9cf")
	env.ambient_light_energy = 0.65
	env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	env.fog_enabled = true
	env.fog_light_color = Color("94a4ae")
	env.fog_density = 0.003
	world.environment = env
	add_child(world)
	var sun := DirectionalLight3D.new()
	sun.rotation_degrees = Vector3(-48, 38, 0)
	sun.light_color = Color("ffddb1")
	sun.light_energy = 1.15
	sun.shadow_enabled = true
	add_child(sun)

func _make_player() -> void:
	player = Node3D.new()
	player.name = "Player"
	add_child(player)
	_box(player, Vector3(0,1.0,0), Vector3(.66,1.35,.4), Color("243b66"))
	_box(player, Vector3(0,1.83,0), Vector3(.43,.43,.42), Color("d3aa8c"))
	_box(player, Vector3(0,2.08,-.06), Vector3(.48,.12,.45), Color("1b2335"))
	_box(player, Vector3(.25,1.2,-.2), Vector3(.28,.18,.65), Color("3b444e"))
	_box(player, Vector3(-.2,.28,0), Vector3(.19,.55,.25), Color("202838"))
	_box(player, Vector3(.2,.28,0), Vector3(.19,.55,.25), Color("202838"))
	camera = Camera3D.new()
	camera.projection = Camera3D.PROJECTION_ORTHOGONAL
	camera.size = 29
	camera.position = Vector3(0,27,31)
	camera.rotation_degrees = Vector3(-42,0,0)
	camera.current = true
	add_child(camera)
	marker = Node3D.new()
	add_child(marker)
	var beacon := MeshInstance3D.new()
	var cyl := CylinderMesh.new()
	cyl.top_radius = .15
	cyl.bottom_radius = 1.6
	cyl.height = 12
	beacon.mesh = cyl
	beacon.material_override = _mat(Color(1,.34,.2,.38), true)
	marker.add_child(beacon)

func _chunk_key(x: int, z: int) -> Vector2i: return Vector2i(x,z)

func _stream_world() -> void:
	var cx := floori(player.position.x / CHUNK)
	var cz := floori(player.position.z / CHUNK)
	for x in range(cx-2,cx+3):
		for z in range(cz-2,cz+3):
			var key := _chunk_key(x,z)
			if abs(x * CHUNK) > WORLD_LIMIT or abs(z * CHUNK) > WORLD_LIMIT: continue
			if not chunks.has(key): _generate_chunk(x,z)
	for key in chunks.keys():
		if abs(key.x-cx)>2 or abs(key.y-cz)>2:
			chunks[key].queue_free()
			chunks.erase(key)

func _generate_chunk(cx: int, cz: int) -> void:
	var local := RandomNumberGenerator.new()
	local.seed = 98761 + cx * 58183 + cz * 137461
	var root := Node3D.new()
	root.position = Vector3(cx*CHUNK,0,cz*CHUNK)
	add_child(root)
	chunks[_chunk_key(cx,cz)] = root
	var district := _district(root.position)
	var ground_color := Color("566c58") if district == 0 else Color("656b70") if district == 1 else Color("716658") if district == 2 else Color("6e7770")
	_box(root, Vector3(45,-.2,45), Vector3(90,.4,90), ground_color)
	_box(root, Vector3(45,.01,45), Vector3(12,.04,90), Color("30383e"))
	_box(root, Vector3(45,.02,45), Vector3(90,.04,12), Color("30383e"))
	for i in range(7):
		var x := local.randf_range(7,83)
		var z := local.randf_range(7,83)
		if abs(x-45)<10 or abs(z-45)<10: continue
		if district == 0 and local.randf() < .38:
			_make_tree(root,Vector3(x,0,z),local)
		else:
			var height := local.randf_range(6,18) if district != 2 else local.randf_range(4,10)
			var size := Vector3(local.randf_range(7,13),height,local.randf_range(7,13))
			var palette := [Color("9a9383"),Color("79868a"),Color("b0a394"),Color("717b78")]
			_box(root,Vector3(x,height*.5,z),size,palette[local.randi_range(0,3)])
			_box(root,Vector3(x,height+.15,z),Vector3(size.x+.7,.3,size.z+.7),Color("3b484d"))
			for floor_n in range(1,int(height/2.8)):
				for col in range(3):
					var wx := x-size.x*.35+col*size.x*.35
					_box(root,Vector3(wx,floor_n*2.6,z+size.z*.505),Vector3(.7,.95,.05),Color("bdc5a9") if local.randf()<.25 else Color("3d525d"),local.randf()<.2)
	for i in range(8):
		var px := 45.0 if i%2==0 else local.randf_range(10,80)
		var pz := local.randf_range(7,83) if i%2==0 else 45.0
		_box(root,Vector3(px,.045,pz),Vector3(.25,.05,3.3),Color("a5aaa3"))
	for i in range(3):
		var lx := 37.0 if i%2==0 else 53.0
		var lz := 12.0+i*31.0
		_box(root,Vector3(lx,2.4,lz),Vector3(.12,4.8,.12),Color("2b3338"))
		_box(root,Vector3(lx,4.9,lz),Vector3(.8,.25,.8),Color("ffe3a0"),true)
	if local.randf()<.52:
		var loot := Node3D.new()
		loot.position = Vector3(local.randf_range(12,77),.55,local.randf_range(12,77))
		loot.set_meta("loot",true)
		root.add_child(loot)
		_box(loot,Vector3.ZERO,Vector3(1.1,1.1,1.1),Color("53ba92"),true)

func _district(pos: Vector3) -> int:
	if pos.x < -100 and pos.z > 90: return 0
	if pos.x > 200 and pos.z > 100: return 2
	if pos.z > 330: return 3
	return 1

func _make_tree(parent: Node3D, pos: Vector3, local: RandomNumberGenerator) -> void:
	_box(parent,pos+Vector3(0,2,0),Vector3(.45,4,.45),Color("493b30"))
	var crown := MeshInstance3D.new()
	var mesh := SphereMesh.new()
	mesh.radius = local.randf_range(2.3,3.8)
	mesh.height = mesh.radius*2
	crown.mesh = mesh
	crown.material_override = _mat(Color("3c6652"))
	crown.position = pos+Vector3(0,5,0)
	parent.add_child(crown)

func _make_ui() -> void:
	var canvas := CanvasLayer.new()
	add_child(canvas)
	hud = Control.new()
	hud.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	canvas.add_child(hud)
	var top := PanelContainer.new()
	top.position = Vector2(18,16)
	top.custom_minimum_size = Vector2(390,106)
	hud.add_child(top)
	var vb := VBoxContainer.new()
	top.add_child(vb)
	title_label = Label.new()
	title_label.add_theme_font_size_override("font_size",23)
	vb.add_child(title_label)
	objective_label = Label.new()
	objective_label.add_theme_font_size_override("font_size",15)
	vb.add_child(objective_label)
	hint_label = Label.new()
	hint_label.add_theme_color_override("font_color",Color("ffca86"))
	vb.add_child(hint_label)
	var bars := VBoxContainer.new()
	bars.position = Vector2(18,135)
	bars.custom_minimum_size = Vector2(225,45)
	hud.add_child(bars)
	health_bar = ProgressBar.new()
	health_bar.max_value = 100
	health_bar.show_percentage = false
	bars.add_child(health_bar)
	stamina_bar = ProgressBar.new()
	stamina_bar.max_value = 100
	stamina_bar.show_percentage = false
	bars.add_child(stamina_bar)
	status_label = Label.new()
	status_label.set_anchors_preset(Control.PRESET_TOP_RIGHT)
	status_label.position = Vector2(-330,18)
	status_label.custom_minimum_size = Vector2(310,60)
	status_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	status_label.add_theme_font_size_override("font_size",19)
	hud.add_child(status_label)
	var pause_button := _button(hud,"☰",Vector2(-75,84),Vector2(55,55),Control.PRESET_TOP_RIGHT)
	pause_button.pressed.connect(func(): _show_menu(true))
	var shoot_button := _button(hud,"ОГОНЬ",Vector2(-165,-145),Vector2(140,110),Control.PRESET_BOTTOM_RIGHT)
	shoot_button.button_down.connect(func(): shooting=true)
	shoot_button.button_up.connect(func(): shooting=false)
	var run_button := _button(hud,"БЕГ",Vector2(-295,-100),Vector2(115,66),Control.PRESET_BOTTOM_RIGHT)
	run_button.button_down.connect(func(): sprinting=true)
	run_button.button_up.connect(func(): sprinting=false)
	var act_button := _button(hud,"ДЕЙСТВИЕ",Vector2(-165,-225),Vector2(140,65),Control.PRESET_BOTTOM_RIGHT)
	act_button.pressed.connect(_action)
	var heal_button := _button(hud,"+",Vector2(-235,-225),Vector2(60,65),Control.PRESET_BOTTOM_RIGHT)
	heal_button.pressed.connect(_heal)
	var reload_button := _button(hud,"↻",Vector2(-65,-225),Vector2(60,65),Control.PRESET_BOTTOM_RIGHT)
	reload_button.pressed.connect(_reload)
	minimap = Control.new()
	minimap.set_anchors_preset(Control.PRESET_TOP_RIGHT)
	minimap.position = Vector2(-188,160)
	minimap.custom_minimum_size = Vector2(160,160)
	minimap.draw.connect(_draw_minimap)
	hud.add_child(minimap)
	menu = PanelContainer.new()
	menu.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	canvas.add_child(menu)
	var center := CenterContainer.new()
	menu.add_child(center)
	var col := VBoxContainer.new()
	col.custom_minimum_size = Vector2(440,0)
	center.add_child(col)
	var logo := Label.new()
	logo.text = "НУ И СХОДИЛ…\nРАЙОН"
	logo.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	logo.add_theme_font_size_override("font_size",54)
	logo.add_theme_color_override("font_color",Color("f05b49"))
	col.add_child(logo)
	var sub := Label.new()
	sub.text = "Открытый район • пять сюжетных операций • свободное исследование"
	sub.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	sub.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	col.add_child(sub)
	var start := Button.new()
	start.text = "ПРОДОЛЖИТЬ"
	start.custom_minimum_size.y = 58
	start.pressed.connect(func(): _show_menu(false))
	col.add_child(start)
	var reset := Button.new()
	reset.text = "НОВАЯ ИГРА"
	reset.custom_minimum_size.y = 48
	reset.pressed.connect(_new_game)
	col.add_child(reset)
	var guide := Label.new()
	guide.text = "Левая часть экрана — движение. Кнопки справа — бой и действия.\nПК: WASD, Shift, мышь, E, R, H. Прогресс сохраняется."
	guide.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	guide.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	col.add_child(guide)

func _button(parent: Control, label: String, pos: Vector2, size: Vector2, preset: Control.LayoutPreset) -> Button:
	var b := Button.new()
	b.text = label
	b.set_anchors_preset(preset)
	b.position = pos
	b.custom_minimum_size = size
	b.modulate = Color(1,1,1,.83)
	parent.add_child(b)
	return b

func _show_menu(show: bool) -> void:
	paused = show
	menu.visible = show
	hud.visible = not show
	shooting = false
	Input.mouse_mode = Input.MOUSE_MODE_VISIBLE

func _new_game() -> void:
	mission=0
	health=100
	stamina=100
	ammo=30
	medkits=3
	score=0
	player.position=Vector3.ZERO
	_save()
	_update_mission()
	_show_menu(false)

func _process(delta: float) -> void:
	if paused: return
	elapsed += delta
	cooldown=maxf(0,cooldown-delta)
	invincible=maxf(0,invincible-delta)
	var movement := Vector2.ZERO
	if Input.is_key_pressed(KEY_A): movement.x-=1
	if Input.is_key_pressed(KEY_D): movement.x+=1
	if Input.is_key_pressed(KEY_W): movement.y-=1
	if Input.is_key_pressed(KEY_S): movement.y+=1
	movement += stick_vector
	movement=movement.limit_length(1)
	var run_now := sprinting or Input.is_key_pressed(KEY_SHIFT)
	var speed := 14.0 if run_now and stamina>0 else 8.0
	if movement.length()>.1:
		player.position += Vector3(movement.x,0,movement.y)*speed*delta
		player.rotation.y = lerp_angle(player.rotation.y,atan2(-movement.x,-movement.y),minf(1,delta*9))
		if run_now: stamina=maxf(0,stamina-19*delta)
	else: stamina=minf(100,stamina+23*delta)
	player.position.x=clampf(player.position.x,-WORLD_LIMIT,WORLD_LIMIT)
	player.position.z=clampf(player.position.z,-WORLD_LIMIT,WORLD_LIMIT)
	camera.position=camera.position.lerp(player.position+Vector3(0,27,31),minf(1,delta*4))
	marker.rotation.y += delta*.65
	_stream_world()
	_update_drones(delta)
	if shooting or Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT): _shoot()
	_check_loot()
	_check_mission()
	health_bar.value=health
	stamina_bar.value=stamina
	status_label.text="ПАТРОНЫ %d / 30\nАПТЕЧКИ %d   •   ОЧКИ %d" % [ammo,medkits,score]
	minimap.queue_redraw()
	if health<=0: _respawn()

func _unhandled_input(event: InputEvent) -> void:
	if paused: return
	if event is InputEventKey and event.pressed:
		if event.keycode==KEY_ESCAPE: _show_menu(true)
		if event.keycode==KEY_E: _action()
		if event.keycode==KEY_R: _reload()
		if event.keycode==KEY_H: _heal()
	if event is InputEventScreenTouch:
		if event.pressed and event.position.x < get_viewport().get_visible_rect().size.x*.45:
			stick_id=event.index
			stick_origin=event.position
		elif not event.pressed and event.index==stick_id:
			stick_id=-1
			stick_vector=Vector2.ZERO
	if event is InputEventScreenDrag and event.index==stick_id:
		stick_vector=((event.position-stick_origin)/80).limit_length(1)

func _spawn_drone(pos: Vector3, tough := false) -> void:
	var drone := Node3D.new()
	drone.position=pos+Vector3(0,4,0)
	drone.set_meta("hp",5 if tough else 2)
	drone.set_meta("phase",rng.randf_range(0,TAU))
	add_child(drone)
	_box(drone,Vector3.ZERO,Vector3(1.5,.42,1.1),Color("242c35"))
	for x in [-1.1,1.1]:
		for z in [-.8,.8]:
			_box(drone,Vector3(x,.05,z),Vector3(.7,.08,.7),Color("59636b"))
	_box(drone,Vector3(0,-.23,-.6),Vector3(.25,.18,.1),Color("f34236"),true)
	drones.append(drone)

func _update_drones(delta: float) -> void:
	if drones.size()<7 and rng.randf()<delta*.21:
		var angle := rng.randf_range(0,TAU)
		_spawn_drone(player.position+Vector3(cos(angle)*rng.randf_range(25,52),0,sin(angle)*rng.randf_range(25,52)))
	for drone in drones.duplicate():
		if not is_instance_valid(drone):
			drones.erase(drone)
			continue
		var dist := drone.position.distance_to(player.position)
		if dist>85:
			drone.queue_free()
			drones.erase(drone)
			continue
		var phase: float=drone.get_meta("phase")
		drone.position.y=4+sin(elapsed*2+phase)*.55
		if dist>7:
			var direction := (player.position-drone.position).normalized()
			drone.position += Vector3(direction.x,0,direction.z)*delta*4.5
		if dist<14 and rng.randf()<delta*.33 and invincible<=0:
			health-=8
			invincible=.8
			_play("hit")
			hint_label.text="ДРОН АТАКУЕТ — двигайся и стреляй!"

func _shoot() -> void:
	if cooldown>0 or ammo<=0: return
	cooldown=.16
	ammo-=1
	_play("shot")
	var target: Node3D = null
	var best := 32.0
	for drone in drones:
		var d := drone.position.distance_to(player.position)
		if d<best:
			best=d
			target=drone
	if target:
		var hp: int=target.get_meta("hp")-1
		target.set_meta("hp",hp)
		if hp<=0:
			_detonate(target.position)
			target.queue_free()
			drones.erase(target)
			score+=10
			_save()
	if ammo==0: hint_label.text="ПАТРОНЫ КОНЧИЛИСЬ • нажми ↻"

func _detonate(pos: Vector3) -> void:
	for i in range(8):
		var spark := _box(self,pos,Vector3(.3,.3,.3),Color("ff9e4d"),true)
		particles.append({"node":spark,"vel":Vector3(rng.randf_range(-8,8),rng.randf_range(2,9),rng.randf_range(-8,8)),"life":.55})

func _check_loot() -> void:
	for root in chunks.values():
		for item in root.get_children():
			if item.has_meta("loot") and item.global_position.distance_to(player.position)<2.3:
				ammo=mini(30,ammo+12)
				medkits=mini(5,medkits+1)
				score+=5
				_play("pickup")
				hint_label.text="ПРИПАСЫ: патроны и аптечка"
				item.queue_free()
				_save()

func _check_mission() -> void:
	if mission>=GOALS.size(): return
	var point: Vector3=GOALS[mission].point
	var dist := player.position.distance_to(point)
	if dist<12:
		if GOALS[mission].type=="fight":
			if not using_action:
				using_action=true
				for i in range(3): _spawn_drone(point+Vector3(rng.randf_range(-9,9),0,rng.randf_range(-9,9)),true)
			if drones.size()<=1: _complete_mission()
		else:
			hint_label.text="ЦЕЛЬ РЯДОМ • нажми ДЕЙСТВИЕ / E"
	else:
		hint_label.text="До цели: %d м  •  исследуй район и собирай припасы" % int(dist)

func _action() -> void:
	if paused or mission>=GOALS.size(): return
	if player.position.distance_to(GOALS[mission].point)>12: return
	if GOALS[mission].type!="fight": _complete_mission()

func _complete_mission() -> void:
	mission+=1
	using_action=false
	score+=100
	health=minf(100,health+35)
	ammo=30
	_play("complete")
	_save()
	_update_mission()
	if mission>=GOALS.size():
		_show_menu(true)
		var logo: Label=menu.find_children("","Label",true,false)[0]
		logo.text="НУ И ДОШЛИ!\nРАЙОН СПАСЁН"

func _update_mission() -> void:
	if mission>=GOALS.size():
		title_label.text="Все операции завершены"
		objective_label.text="Мир открыт для исследования"
		marker.visible=false
		return
	var data: Dictionary=GOALS[mission]
	title_label.text="%02d / 05  %s" % [mission+1,data.name]
	objective_label.text=data.brief
	marker.position=data.point+Vector3(0,6,0)
	marker.visible=true

func _reload() -> void:
	if ammo==30: return
	ammo=30
	hint_label.text="МАГАЗИН ЗАРЯЖЕН"
	_play("click")

func _heal() -> void:
	if medkits<=0 or health>=100: return
	medkits-=1
	health=minf(100,health+45)
	_play("pickup")
	_save()

func _respawn() -> void:
	health=100
	ammo=30
	player.position=Vector3.ZERO
	hint_label.text="Тебя эвакуировали к началу района"
	_save()

func _draw_minimap() -> void:
	minimap.draw_rect(Rect2(Vector2.ZERO,Vector2(160,160)),Color(0.025,0.04,0.055,.78))
	for i in range(0,160,20):
		minimap.draw_line(Vector2(i,0),Vector2(i,160),Color(.5,.55,.58,.14))
		minimap.draw_line(Vector2(0,i),Vector2(160,i),Color(.5,.55,.58,.14))
	minimap.draw_circle(Vector2(80,80),4,Color("f2f5ee"))
	if mission<GOALS.size():
		var off: Vector3=(GOALS[mission].point-player.position)*.16
		minimap.draw_circle(Vector2(80+clampf(off.x,-73,73),80+clampf(off.z,-73,73)),5,Color("f75a44"))
	for drone in drones:
		var off: Vector3=(drone.position-player.position)*.16
		if absf(off.x)<76 and absf(off.z)<76:
			minimap.draw_circle(Vector2(80+off.x,80+off.z),2.5,Color("ffb450"))

func _play(name: String) -> void:
	if not sound.has(name): return
	var p := AudioStreamPlayer.new()
	p.stream=sound[name]
	p.volume_db=-7
	add_child(p)
	p.finished.connect(p.queue_free)
	p.play()

func _save() -> void:
	var file := FileAccess.open("user://save.json",FileAccess.WRITE)
	if file:
		file.store_string(JSON.stringify({"mission":mission,"score":score,"medkits":medkits,"x":player.position.x,"z":player.position.z}))

func _load_save() -> void:
	if not FileAccess.file_exists("user://save.json"): return
	var file := FileAccess.open("user://save.json",FileAccess.READ)
	if not file: return
	var data=JSON.parse_string(file.get_as_text())
	if data is Dictionary:
		mission=clampi(int(data.get("mission",0)),0,GOALS.size())
		score=int(data.get("score",0))
		medkits=int(data.get("medkits",3))
		player.position=Vector3(float(data.get("x",0)),0,float(data.get("z",0)))
