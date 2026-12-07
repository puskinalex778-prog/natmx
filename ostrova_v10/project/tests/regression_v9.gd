extends Node
## Regression tests for v9 / 1.4.0. Run only with a disposable user directory.
var passed = 0
var failed = 0


func check(value: bool, title: String) -> void:
	if value:
		passed += 1
	else:
		failed += 1
		push_error("V9 FAIL: " + title)


func settle() -> void:
	for i in 5:
		await get_tree().process_frame


func _ready() -> void:
	await settle()
	get_tree().root.theme = UIKit.build_theme()
	Settings.reduce_motion = true
	var pid = Profiles.create_profile("Проверка v9", "girl", "kid_d", 2)
	Profiles.select(pid)
	check_catalogue()
	check_rules()
	await check_fix()
	await check_drag()
	await check_character_states()
	await check_skip()
	Profiles.delete_profile(pid)
	print("V9 REGRESSIONS: passed %d, failed %d" % [passed, failed])
	get_tree().quit(1 if failed > 0 else 0)


func check_catalogue() -> void:
	var ids = {}
	for a in Achievements.LIST:
		check(not ids.has(a["id"]), "unique achievement " + a["id"])
		ids[a["id"]] = true
		check(ArtLib.tex("rewards/" + Achievements.reward_for(a["id"])) != null, "reward texture " + a["id"])
	check(ids.size() == 36, "36 achievements")
	check(Profiles.award("answers_25"), "award once")
	check(not Profiles.award("answers_25"), "no duplicate award")
	check(Profiles.progress()["achievements"].has("answers_25"), "award saved")


func check_rules() -> void:
	var p = {"answers": [], "sessions": [], "daily": {}, "grades": {}, "stars": 299}
	for i in 24:
		p["answers"].append({"o": "first"})
	var rules = Achievements.progress_rules(p)
	check(not rules["answers_25"] and rules["chain_10"], "24 answers boundary")
	p["answers"].append({"o": "first"})
	check(Achievements.progress_rules(p)["answers_25"], "25 answers boundary")
	check(not rules["stars_300"], "299 stars boundary")
	p["stars"] = 300
	check(Achievements.progress_rules(p)["stars_300"], "300 stars boundary")
	for i in 7:
		p["daily"][str(i)] = 1.0
	check(Achievements.progress_rules(p)["days_7"], "7 distinct days")
	p["daily"]["6"] = 0.5
	check(not Achievements.progress_rules(p)["days_7"], "short visit excluded")
	for i in 3:
		p["sessions"].append({"total": 10, "first": 10, "solved": 10})
	check(Achievements.progress_rules(p)["perfect_3"], "3 perfect sessions")
	p["answers"] = [{"o": "first"}, {"o": "first"}, {"o": "failed"}, {"o": "first"}, {"o": "first"}, {"o": "first"}, {"o": "first"}]
	check(not Achievements.progress_rules(p)["chain_5"], "mistake resets chain")


func check_fix() -> void:
	var task = {"id": "fix-v9", "type": "fix", "tokens": ["14", "15", "16", "18"], "wrong": 3, "answer": "17", "options": ["17", "19", "20"], "highlight_context": [2, 3]}
	var view = TaskView.create(task)
	add_child(view)
	await settle()
	view._pick_token(3)
	view._pick_repl("17")
	view._on_check()
	check(view._tokens[2].text == "16" and view._tokens[3].text == "17", "corrected tokens 16 and 17")
	check(view._context_label.visible and view._context_label.text == "16 → 17", "corrected context visible")
	check(not view._opts_box.visible, "old 18/replacement choices hidden")
	view.queue_free()
	await settle()


func check_drag() -> void:
	var specimens = [
		{"type": "match", "pairs": [["17", "семнадцать"], ["11", "одиннадцать"], ["14", "четырнадцать"], ["20", "двадцать"]]},
	]
	# Include every other task type that uses the shared DragHelper.
	var seen = {"match": true}
	for tp in Content.topics(2, "math"):
		for t in Content.tasks(tp["id"]):
			if t["type"] in ["sort", "order", "build"] and not seen.has(t["type"]):
				seen[t["type"]] = true
				specimens.append(t)
	for task in specimens:
		var view = TaskView.create(task)
		view.size = Vector2(1000, 500)
		add_child(view)
		await settle()
		var helper: DragHelper = view.get("_drag")
		check(helper != null and helper._cards.size() > 0, "drag helper " + task["type"])
		if helper != null and helper._cards.size() > 0:
			var card: Control = helper._cards[0]["node"]
			var before = card.get_global_rect().size
			helper._drag_card = card
			helper._drag_id = helper._cards[0]["id"]
			helper._grab_offset = before * 0.5
			helper._begin_ghost(card.global_position + before * 0.5)
			await settle()
			check(helper._ghost.get_global_rect().size.is_equal_approx(before), "ghost exact dimensions " + task["type"])
			var visual: Control = helper._ghost.get_child(0)
			check(visual.get_global_rect().size.is_equal_approx(before), "visual exact dimensions " + task["type"])
			check(is_zero_approx(helper._ghost.rotation) and helper._ghost.scale == Vector2.ONE, "no rotation or enlargement")
			helper._cancel_drag()
			check(is_equal_approx(card.modulate.a, 1.0), "cancel restores original")
		view.queue_free()
		await settle()


func check_character_states() -> void:
	var actor = CharacterView.new("robot")
	add_child(actor)
	await settle()
	for state in ["idle", "wave", "walk", "happy", "finish", "support", "think", "explain", "look", "nod", "stretch", "sleep"]:
		actor.set_state(state)
		await settle()
		check(actor.state == state and actor._pick_pose_tex() != null, "character state " + state)
	actor.set_state("wave", 0.05)
	await get_tree().create_timer(0.02).timeout
	actor.set_state("wave", 0.2)
	await get_tree().create_timer(0.06).timeout
	check(actor.state == "wave", "old timer cannot reset renewed same state")
	actor.queue_free()
	await settle()


func check_skip() -> void:
	var host = Control.new()
	var overlay = Control.new()
	add_child(host)
	add_child(overlay)
	UIKit.full_rect(host)
	UIKit.full_rect(overlay)
	Router.setup(host, overlay)
	Router.reset_to("story")
	await settle()
	var story = Router.current_screen()
	story._skip()
	await settle()
	check(Router.current_name() == "lesson", "skip immediately exits story")
	Router.reset_to("map", {"intro": false})
	await settle()
	# First-run skip creates a valid default profile, saves settings, no intro timer.
	Router.reset_to("welcome")
	await settle()
	var welcome = Router.current_screen()
	welcome._skip_intro = true
	welcome._finish()
	await settle()
	check(Settings.onboarding_done and Profiles.current().get("name", "") != "", "first-run skip persists valid profile")
	check(Router.current_name() == "map", "first-run skip goes to map")
	await get_tree().create_timer(0.7).timeout
	check(Router.current_name() == "map", "intro not reopened after skip")
	Profiles.delete_profile(Profiles.current_id())
