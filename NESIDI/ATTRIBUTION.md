# Изображения, источники и лицензии

## Новые изображения версии 1.1

25 WebP-файлов в `app/src/main/res/drawable-nodpi/`:

- `ex_*.webp` (12 шт.) — статичные иллюстрации упражнений, созданы с помощью ИИ по описаниям из каталога.
- `atlas_front.webp`, `atlas_back.webp` — упрощённый обзор мышц. Созданы с помощью ИИ с использованием исходной схемы OpenStax сзади как визуального референса; новый рисунок не является точной анатомической копией. Для осторожного соблюдения атрибуции: OpenStax / OpenStax College, Wikimedia Commons, CC BY 4.0; изменения: генеративная перерисовка, удаление линий-указателей, изменение формы, цвета, кадрирование и масштабирование. Эти два производных изображения распространяются с атрибуцией по CC BY 4.0.
- `thoracic_front.webp`, `thoracic_back.webp` — сгенерированные ориентировочные иллюстрации грудной клетки и условного расположения грудного отдела; не точная костная модель.
- `hero_stretch.webp` — сгенерированная иллюстрация главного экрана.
- `guide_*.webp` (8 шт.) — сгенерированные информационные иллюстрации: стол, перерыв, шея, позвоночник, диск, дыхание, кисти и стопы.

Обработка: разделение сгенерированных листов на отдельные изображения, кадрирование с отступами, приведение размера, белая подложка схем, конвертация в WebP. Подписи не встроены в картинки: это текст интерфейса.

ИИ-изображения не проходили медицинскую верификацию. Они могут быть неточными и не заменяют учебник анатомии, медицинское исследование или консультацию. Детали и число костных структур на них нельзя использовать как справочные данные.

## Сохранённые справочные изображения (без изменений)

- `anatomy_front.png` — «Muscles; anterior view; unlabeled.png», на основе OpenStax Anatomy and Physiology. Источник: https://commons.wikimedia.org/wiki/File:Muscles;_anterior_view;_unlabeled.png . Лицензия CC BY 4.0: https://creativecommons.org/licenses/by/4.0/ . Это существующая адаптация OpenStax с удалёнными подписями. Версия 1.1 не меняет этот файл.
- `anatomy_back.png` — «Muscles; posterior view; unlabeled.png», на основе OpenStax Anatomy and Physiology. Источник: https://commons.wikimedia.org/wiki/File:Muscles;_posterior_view;_unlabeled.png . Лицензия CC BY 4.0: https://creativecommons.org/licenses/by/4.0/ . Это существующая адаптация с удалёнными подписями; в версии 1.1 файл не менялся.
- `anatomy_back_deep.png` — «1117 Muscles of the Back.png», OpenStax College. Источник: https://commons.wikimedia.org/wiki/File:1117_Muscles_of_the_Back.png . Лицензия CC BY 3.0: https://creativecommons.org/licenses/by/3.0/ . Без изменений.

Копирование и адаптация этих материалов допускаются с соблюдением их лицензий. Никакой поддержки приложения авторами исходных материалов не подразумевается.

## Источники информационных текстов

Тексты сформулированы для приложения; это не дословная перепечатка и не официальная рекомендация от перечисленных организаций.

- WorkSafe New Zealand: настройка рабочего места https://www.worksafe.govt.nz/topic-and-industry/working-from-home/setting-up-a-healthy-workstation-when-working-from-home
- HSE Ireland: настройка рабочего места https://healthservice.hse.ie/staff/procedures-guidelines/working-from-home/setting-up-your-workspace
- OpenStax: грудная клетка https://openstax.org/books/anatomy-and-physiology/pages/7-4-the-thoracic-cage

Свежие сторонние анатомические файлы в архив не скачаны: прямая сетевая загрузка из среды подготовки была недоступна. Справочные OpenStax PNG взяты из вашего исходного проекта, а не заново с сайта. Генерация работала; лимит не потребовал перехода на сторонние картинки.

## Видео

Внешние видео NHS inform остались из исходного проекта. Ролики не копируются в приложение; пользователь открывает YouTube. Новые картинки карточек — только иллюстрации категорий, не кадры из роликов.


## Version 1.3.0 · Alina and spine school

New original AI-generated 2D illustration sheets: adult fictional character Alina (26), cartoon exercise poses, and six simplified spine educational illustrations. Assets are generated for this project; not taken from NHS. Character face cropped from our generated standing pose is used in the articulated native Canvas character. Original OpenStax attribution above remains unchanged.

Patient-information text was independently summarized from NHS pages, accessed 2026-12-07:
- https://www.nhs.uk/conditions/back-pain/
- https://www.nhs.uk/conditions/slipped-disc/
- https://www.nhs.uk/conditions/osteoporosis/

No NHS endorsement. Neither anatomy art nor exercise animation has undergone clinical validation. These are conceptual illustrations, not diagnostic images or individualized physical therapy.
