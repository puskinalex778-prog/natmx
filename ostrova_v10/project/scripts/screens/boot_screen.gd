extends Control
## A real resource loader. Percentages reflect completed resource/bank work, not a timer.
## Engine/autoload initialization precedes this scene; the static matching splash covers it.
const MAIN_SCENE = "res://scenes/main.tscn"
var auto_enter = true
var _bar: ProgressBar
var _percent: Label
var _status: Label
var _retry: Button
var _paths: Array[String] = []
var _resources: Array[Resource] = []
var _main: PackedScene
var _running = false
var _done = false
var _ready_to_enter = false
var _total = 1.0


func _ready() -> void:
	_build_ui()
	_run_loading.call_deferred()


func _build_ui() -> void:
	mouse_filter = Control.MOUSE_FILTER_STOP
	var background = TextureRect.new()
	background.texture = preload("res://assets/art/boot/loading_pencil.jpg")
	background.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	background.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	UIKit.full_rect(background)
	background.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(background)
	var center = CenterContainer.new()
	UIKit.full_rect(center)
	add_child(center)
	var compact = get_viewport_rect().size.y < 520.0
	var column = UIKit.vbox(8 if compact else 12)
	column.custom_minimum_size.x = minf(650.0, get_viewport_rect().size.x - 64.0)
	center.add_child(column)
	var title = UIKit.label("Острова Знаний", 28 if compact else 36, Color("403b58"), "title", HORIZONTAL_ALIGNMENT_CENTER)
	column.add_child(title)
	var logo = TextureRect.new()
	logo.texture = preload("res://assets/art/boot/firefly_calculator.png")
	var logo_size = clampf(get_viewport_rect().size.y * 0.25, 96.0, 176.0)
	logo.custom_minimum_size = Vector2(logo_size, logo_size)
	logo.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	logo.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	logo.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	column.add_child(logo)
	column.add_child(UIKit.label("Зажигаем искры знаний…", 24, Color("514963"), "round", HORIZONTAL_ALIGNMENT_CENTER))
	_bar = ProgressBar.new()
	_bar.custom_minimum_size = Vector2(0, 42)
	_bar.show_percentage = false
	_bar.step = 0.1
	for entry in [["background", "progress_track"], ["fill", "progress_fill"]]:
		var style = StyleBoxTexture.new()
		style.texture = load("res://assets/art/boot/" + entry[1] + ".png")
		style.texture_margin_left = 18
		style.texture_margin_right = 18
		style.texture_margin_top = 16
		style.texture_margin_bottom = 16
		_bar.add_theme_stylebox_override(entry[0], style)
	column.add_child(_bar)
	_percent = UIKit.label("0%", 24, Color("403b58"), "bold", HORIZONTAL_ALIGNMENT_CENTER)
	column.add_child(_percent)
	_status = UIKit.label("Готовим путешествие…", 18, Color("5a526c"), "body", HORIZONTAL_ALIGNMENT_CENTER)
	column.add_child(_status)
	_retry = UIKit.button("Попробовать ещё раз", Color("76639c"), 22, Vector2(300, 62))
	_retry.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	_retry.visible = false
	_retry.pressed.connect(_run_loading)
	column.add_child(_retry)


func _make_plan() -> void:
	_paths.clear()
	_paths.append(MAIN_SCENE)
	for path in Audio.MUSIC.values():
		if not _paths.has(path):
			_paths.append(path)
	for bg_name in ["sky", "calm", "night"]:
		_paths.append("res://assets/art/bg/" + bg_name + ".jpg")
	for subject in Content.SUBJECTS:
		_paths.append("res://assets/art/islands/" + subject + ".png")
	var kinds = ["lumik", "cloud", "robot", "fox", "raccoon", "cat", "owl"]
	var avatar = str(Profiles.current().get("avatar", "kid_a"))
	kinds.append(avatar)
	for kind in kinds:
		for suffix in ["", "_happy", "_explain", "_support"]:
			_paths.append("res://assets/art/characters/" + kind + suffix + ".png")
	_total = float(_paths.size() + Content.SUBJECTS.size() + 1)


func _progress(completed: float, text: String) -> void:
	var amount = clampf(completed / _total * 100.0, 0.0, 100.0)
	_bar.value = maxf(_bar.value, amount)
	_percent.text = "%d%%" % int(_bar.value)
	_status.text = text


func _fail(text: String) -> void:
	_running = false
	_ready_to_enter = false
	_status.text = text + "\nПроверь установку игры и попробуй снова."
	_retry.visible = true
	push_error(text)


func _run_loading() -> void:
	if _running or _done:
		return
	_running = true
	_retry.visible = false
	_bar.value = 0.0
	_make_plan()
	if Content.registry.is_empty():
		_fail("Не удалось прочитать список учебных тем.")
		return
	Audio.music("menu")
	await get_tree().process_frame
	for i in _paths.size():
		var path = _paths[i]
		var request = ResourceLoader.load_threaded_request(path)
		if request != OK:
			_fail("Не удалось начать загрузку ресурса: " + path.get_file())
			return
		while true:
			var part = []
			var state = ResourceLoader.load_threaded_get_status(path, part)
			_progress(float(i) + (float(part[0]) if part.size() > 0 else 0.0), "Загружаем рисунки и мелодии…")
			if state == ResourceLoader.THREAD_LOAD_LOADED:
				break
			if state == ResourceLoader.THREAD_LOAD_FAILED or state == ResourceLoader.THREAD_LOAD_INVALID_RESOURCE:
				_fail("Не удалось загрузить ресурс: " + path.get_file())
				return
			await get_tree().process_frame
		var resource = ResourceLoader.load_threaded_get(path)
		if resource == null:
			_fail("Пустой ресурс: " + path.get_file())
			return
		_resources.append(resource)
		if path.begins_with("res://assets/art/"):
			var cache_key = path.trim_prefix("res://assets/art/").get_basename()
			ArtLib._cache[cache_key] = resource
		elif path.begins_with("res://assets/audio/music/"):
			Audio._music_cache[path] = resource
		if path == MAIN_SCENE:
			_main = resource as PackedScene
		_progress(float(i + 1), "Рисунки и мелодии готовы…")
		await get_tree().process_frame
	var count = _paths.size()
	for subject in Content.SUBJECTS:
		var bank_key = "g%d_%s" % [Profiles.current_grade(), subject]
		var before = Content.load_errors.size()
		Content._ensure_bank(Profiles.current_grade(), subject)
		if Content.load_errors.size() > before or Content._banks.get(bank_key, {}).is_empty():
			Content._banks.erase(bank_key)
			_fail("Не удалось прочитать задания: " + str(Content.SUBJECT_TITLES[subject]))
			return
		count += 1
		_progress(float(count), "Готовим задания: " + str(Content.SUBJECT_TITLES[subject]))
		await get_tree().process_frame
	if _main == null:
		_fail("Не удалось подготовить главный экран.")
		return
	_progress(_total, "Всё готово! Отправляемся на острова…")
	_ready_to_enter = true
	# Wait for a rendered 100% frame without an arbitrary loading delay.
	await get_tree().process_frame
	await get_tree().process_frame
	if auto_enter:
		_enter_game()


func _enter_game() -> void:
	if _done or not _ready_to_enter:
		return
	_done = true
	var error = get_tree().change_scene_to_packed(_main)
	if error != OK:
		_done = false
		_fail("Не удалось открыть игру.")
