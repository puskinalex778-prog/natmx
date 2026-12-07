extends BaseScreen
## Достижения ребёнка.


func setup(_params: Dictionary) -> void:
	Audio.music("menu")
	make_layout("night", 28, 0.0)
	Achievements.check_all()
	root.add_child(UIKit.top_bar("🏆 Достижения", Router.back))
	var got: Dictionary = Profiles.progress()["achievements"]
	root.add_child(UIKit.label("Получено %d из %d" % [got.size(), Achievements.LIST.size()], 24, Color.WHITE, "bold", HORIZONTAL_ALIGNMENT_CENTER))
	var grid = GridContainer.new()
	grid.columns = 2 if get_viewport_rect().size.x < 1000 else 3
	grid.add_theme_constant_override("h_separation", 14)
	grid.add_theme_constant_override("v_separation", 14)
	grid.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	var i = 0
	for a in Achievements.LIST:
		var has = got.has(a["id"])
		var p = UIKit.panel(Color(1, 1, 1, 0.96) if has else Color(1, 1, 1, 0.35), 22, 14)
		p.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		var v = UIKit.vbox(4)
		var badge = TextureRect.new()
		badge.texture = ArtLib.tex("rewards/" + Achievements.reward_for(a["id"]))
		badge.custom_minimum_size = Vector2(96, 96)
		badge.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		badge.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		badge.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
		badge.modulate = Color.WHITE if has else Color(0.6, 0.6, 0.7, 0.65)
		v.add_child(badge)
		v.add_child(UIKit.label("Получено ✓" if has else "🔒 Пока закрыто", 16, UIKit.C_PRIMARY, "bold", HORIZONTAL_ALIGNMENT_CENTER))
		v.add_child(UIKit.label(a["title"], 22, UIKit.C_TEXT, "bold", HORIZONTAL_ALIGNMENT_CENTER))
		v.add_child(UIKit.label(a["desc"], 17, UIKit.C_MUTED, "body", HORIZONTAL_ALIGNMENT_CENTER))
		p.add_child(v)
		grid.add_child(p)
		UIKit.pop_in.call_deferred(p, minf(i * 0.025, 0.2))
		i += 1
	root.add_child(UIKit.scroll(grid))
