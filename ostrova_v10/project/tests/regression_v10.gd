extends Node
## Runtime checks run by GitHub Actions using a disposable user directory.
var passed = 0
var failed = 0


func check(value: bool, title: String) -> void:
	if value:
		passed += 1
	else:
		failed += 1
		push_error("V10 FAIL: " + title)


func _ready() -> void:
	await get_tree().process_frame
	var pid = Profiles.create_profile("Проверка v10", "girl", "kid_d", 2)
	Profiles.select(pid)
	var icon = load("res://icon.png") as Texture2D
	check(icon != null and icon.get_width() == 512, "launcher icon")
	var paths = {}
	for subject in ["math", "rus", "world", "eng", "read"]:
		var path: String = Audio.MUSIC[subject]
		check(not paths.has(path), "distinct theme path " + subject)
		paths[path] = true
		Audio.music_subject(subject)
		check(Audio.current_music() == subject, "subject routing " + subject)
		var stream = load(path) as AudioStreamOggVorbis
		check(stream != null and stream.get_length() > 30.0, "valid theme " + subject)
	# Rapid switches must not leave an old fade stopping the active player.
	Audio.music("math")
	Audio.music("rus")
	Audio.music("eng")
	await get_tree().create_timer(1.2).timeout
	check(Audio.current_music() == "eng" and Audio._active.playing, "rapid crossfade stable")
	Audio.music("not-a-track")
	check(Audio.current_music() == "eng", "invalid track leaves current music intact")
	Audio.pause_all(true)
	check(Audio._active.stream_paused, "music pauses")
	Audio.pause_all(false)
	check(not Audio._active.stream_paused, "music resumes")
	var boot = load("res://scenes/boot.tscn").instantiate()
	boot.auto_enter = false
	add_child(boot)
	var timeout_at = Time.get_ticks_msec() + 60000
	var last = 0.0
	while not boot._ready_to_enter and Time.get_ticks_msec() < timeout_at:
		await get_tree().process_frame
		check(boot._bar.value >= last, "loading progress monotonic")
		last = boot._bar.value
		if not boot._running and boot._retry.visible:
			break
	check(boot._ready_to_enter and boot._bar.value == 100.0, "boot completes at real 100 percent")
	check(boot._main != null, "main scene loaded")
	check(ArtLib._cache.has("characters/lumik"), "art preloaded and retained")
	check(Audio._music_cache.has(Audio.MUSIC["world"]), "music cache ready")
	boot.queue_free()
	Audio.stop_music()
	Profiles.delete_profile(pid)
	print("V10 REGRESSIONS: passed %d, failed %d" % [passed, failed])
	get_tree().quit(1 if failed > 0 else 0)
