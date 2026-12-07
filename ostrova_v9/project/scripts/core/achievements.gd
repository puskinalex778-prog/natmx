class_name Achievements
extends RefCounted
## Список достижений и проверка условий.

const LIST := [
	{"id": "first_lesson", "icon": "🌟", "title": "Первая искра", "desc": "Пройди первую тему"},
	{"id": "five_topics", "icon": "🔥", "title": "Пять фонариков", "desc": "Пройди 5 тем"},
	{"id": "twenty_topics", "icon": "🏮", "title": "Светлый путь", "desc": "Пройди 20 тем"},
	{"id": "fifty_topics", "icon": "🗼", "title": "Хранитель маяка", "desc": "Пройди 50 тем"},
	{"id": "perfect", "icon": "💎", "title": "Без единой ошибки", "desc": "Пройди тему, ответив верно с первой попытки на все задания"},
	{"id": "stars_10", "icon": "⭐", "title": "Звездочёт", "desc": "Собери 10 звёзд"},
	{"id": "stars_50", "icon": "🌠", "title": "Звездопад", "desc": "Собери 50 звёзд"},
	{"id": "stars_150", "icon": "🌌", "title": "Млечный путь", "desc": "Собери 150 звёзд"},
	{"id": "fixer", "icon": "🛠️", "title": "Работа над ошибками", "desc": "Исправь 5 ошибок при повторении"},
	{"id": "fixer_25", "icon": "🧰", "title": "Мастер исправлений", "desc": "Исправь 25 ошибок при повторении"},
	{"id": "break_taker", "icon": "🧘", "title": "Умею отдыхать", "desc": "Сделай разминку во время перерыва"},
	{"id": "mult_explorer", "icon": "🔍", "title": "Исследователь умножения", "desc": "Изучи, как устроено умножение"},
	{"id": "mult_20", "icon": "✖️", "title": "Двадцать фактов", "desc": "Освой 20 фактов таблицы умножения"},
	{"id": "mult_all", "icon": "🏆", "title": "Таблица покорена", "desc": "Освой все факты таблицы умножения"},
	{"id": "subject_math", "icon": "🔢", "title": "Мастер Острова Чисел", "desc": "Пройди все темы математики своего класса"},
	{"id": "subject_rus", "icon": "📝", "title": "Мастер Острова Слов", "desc": "Пройди все темы русского языка своего класса"},
	{"id": "subject_world", "icon": "🌍", "title": "Мастер Зелёного острова", "desc": "Пройди все темы окружающего мира своего класса"},
	{"id": "subject_eng", "icon": "⚓", "title": "Капитан Порта Hello", "desc": "Пройди все темы английского языка своего класса"},
	{"id": "subject_read", "icon": "📚", "title": "Хранитель сказок", "desc": "Пройди все темы литературного чтения своего класса"},
	{"id": "story_end", "icon": "👑", "title": "Свет вернулся!", "desc": "Пройди весь сюжет своего класса"},
	{"id": "days_3", "icon": "📅", "title": "Три дня подряд", "desc": "Занимайся три дня подряд"},
	{"id": "answers_25", "icon": "📘", "title": "Первые открытия", "desc": "Дай 25 верных ответов с первой попытки", "reward": "book"},
	{"id": "answers_100", "icon": "🚀", "title": "Разгон знаний", "desc": "Дай 100 верных ответов с первой попытки", "reward": "rocket"},
	{"id": "answers_500", "icon": "🦉", "title": "Большая мудрость", "desc": "Дай 500 верных ответов с первой попытки", "reward": "owl"},
	{"id": "chain_5", "icon": "🌈", "title": "Радуга ответов", "desc": "Ответь верно с первой попытки 5 раз подряд", "reward": "rainbow"},
	{"id": "chain_10", "icon": "💠", "title": "Кристальная серия", "desc": "Ответь верно с первой попытки 10 раз подряд", "reward": "gem"},
	{"id": "subjects_3", "icon": "🧭", "title": "Путешественник", "desc": "Пройди хотя бы одну тему по 3 предметам", "reward": "compass"},
	{"id": "subjects_5", "icon": "🌍", "title": "Весь архипелаг", "desc": "Пройди хотя бы одну тему по всем 5 предметам", "reward": "globe"},
	{"id": "perfect_3", "icon": "💎", "title": "Три кристалла", "desc": "Заверши 3 занятия от 10 заданий без ошибок и подсказок", "reward": "gem"},
	{"id": "perfect_10", "icon": "👑", "title": "Корона знаний", "desc": "Заверши 10 занятий от 10 заданий без ошибок и подсказок", "reward": "crown"},
	{"id": "sessions_10", "icon": "🏮", "title": "Свет знаний", "desc": "Заверши 10 занятий, решив не менее 60% заданий", "reward": "lantern"},
	{"id": "sessions_30", "icon": "🏆", "title": "Кубок исследователя", "desc": "Заверши 30 занятий, решив не менее 60% заданий", "reward": "trophy"},
	{"id": "days_7", "icon": "⭐", "title": "Неделя открытий", "desc": "Позанимайся не менее минуты в 7 разных днях", "reward": "star"},
	{"id": "days_14", "icon": "🌈", "title": "Коллекционер дней", "desc": "Позанимайся не менее минуты в 14 разных днях", "reward": "rainbow"},
	{"id": "comeback_5", "icon": "💚", "title": "Не сдаюсь!", "desc": "Исправь ответ после ошибки в 5 заданиях", "reward": "heart_gear"},
	{"id": "stars_300", "icon": "👑", "title": "Золотой архипелаг", "desc": "Собери 300 звёзд", "reward": "crown"},
]


static func info(id: String) -> Dictionary:
	for a in LIST:
		if a["id"] == id:
			return a
	return {"id": id, "icon": "🏅", "title": id, "desc": ""}


static func reward_for(id: String) -> String:
	var entry = info(id)
	if entry.has("reward"):
		return str(entry["reward"])
	if id.begins_with("stars_"):
		return "star"
	if id.begins_with("fixer") or id == "break_taker":
		return "heart_gear"
	if id == "perfect":
		return "gem"
	if id.begins_with("subject_"):
		return {"subject_read": "book", "subject_world": "globe", "subject_eng": "compass", "subject_math": "owl", "subject_rus": "book"}.get(id, "trophy")
	if id == "story_end":
		return "crown"
	if id.begins_with("mult_"):
		return "rocket"
	return "lantern"


static func progress_rules(pr: Dictionary) -> Dictionary:
	# Pure function: can be boundary-tested without saving or creating profiles.
	var correct = 0
	var corrected = 0
	var chain = 0
	var best_chain = 0
	for answer in pr.get("answers", []):
		if answer.get("o", "") == "first":
			correct += 1
			chain += 1
			best_chain = maxi(best_chain, chain)
		else:
			chain = 0
		if answer.get("o", "") == "corrected":
			corrected += 1
	var perfect_count = 0
	var sessions = 0
	var subjects = {}
	for session in pr.get("sessions", []):
		var total = int(session.get("total", 0))
		if total > 0 and int(session.get("solved", 0)) * 10 >= total * 6:
			sessions += 1
		if total >= 10 and int(session.get("first", 0)) == total:
			perfect_count += 1
	for grade in pr.get("grades", {}).values():
		for topic in grade.get("topics", {}):
			if grade["topics"][topic].get("status", "") == "done":
				var parts = str(topic).split(".")
				if parts.size() > 1:
					subjects[parts[1]] = true
	var days = 0
	for minutes in pr.get("daily", {}).values():
		if float(minutes) >= 1.0:
			days += 1
	return {
		"answers_25": correct >= 25, "answers_100": correct >= 100, "answers_500": correct >= 500,
		"chain_5": best_chain >= 5, "chain_10": best_chain >= 10,
		"subjects_3": subjects.size() >= 3, "subjects_5": subjects.size() >= 5,
		"perfect_3": perfect_count >= 3, "perfect_10": perfect_count >= 10,
		"sessions_10": sessions >= 10, "sessions_30": sessions >= 30,
		"days_7": days >= 7, "days_14": days >= 14,
		"comeback_5": corrected >= 5, "stars_300": int(pr.get("stars", 0)) >= 300,
	}


static func check_all() -> Array:
	var got = []
	var pr: Dictionary = Profiles.progress()
	var grade = Profiles.current_grade()
	var done = 0
	for g in pr["grades"]:
		for t in pr["grades"][g]["topics"]:
			if pr["grades"][g]["topics"][t]["status"] == "done":
				done += 1
	var rules = {"first_lesson": done >= 1, "five_topics": done >= 5, "twenty_topics": done >= 20, "fifty_topics": done >= 50,
		"stars_10": int(pr.get("stars", 0)) >= 10, "stars_50": int(pr.get("stars", 0)) >= 50, "stars_150": int(pr.get("stars", 0)) >= 150}
	var fixed = 0
	for e in pr["errors"].values():
		if e["status"] == "fixed" and int(e.get("repeats", 0)) > 0:
			fixed += 1
	rules["fixer"] = fixed >= 5
	rules["fixer_25"] = fixed >= 25
	var mf = MultTrainer.mastered_facts(grade).size()
	rules["mult_20"] = mf >= 20
	rules["mult_all"] = mf >= 55
	for s in Content.SUBJECTS:
		var all_done = true
		var lst = Content.topics(grade, s)
		for t in lst:
			if not Profiles.is_done(t["id"]):
				all_done = false
				break
		rules["subject_" + s] = all_done and lst.size() > 0
	var days: Dictionary = pr.get("daily", {})
	var streak = 0
	var now = int(Time.get_unix_time_from_system())
	for i in 3:
		var dkey = Time.get_date_string_from_unix_time(now - i * 86400)
		if float(days.get(dkey, 0.0)) > 0.5:
			streak += 1
	rules["days_3"] = streak >= 3
	rules.merge(progress_rules(pr))
	for k in rules:
		if rules[k] and Profiles.award(k):
			got.append(k)
	return got
