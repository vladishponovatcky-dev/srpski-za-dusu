# -*- coding: utf-8 -*-
"""Библиотека видео. Только официальные источники; где канал может переехать — ссылка на поиск YouTube."""
from urllib.parse import quote_plus

def yt(q):
    return "https://www.youtube.com/results?search_query=" + quote_plus(q)

def I(title, desc, url, kind):
    return dict(title=title, desc=desc, url=url, kind=kind)

SECTIONS = [
  dict(title="Уроки по темам", subtitle="грамматика и произношение с объяснениями", items=[
    I("Падежи (padeži)", "Объяснения падежей на примерах — дополняют справочник.", yt("Serbian grammatical cases padeži lesson"), "Поиск"),
    I("Прошедшее время", "Perfekat: radio sam, bila sam — как и когда.", yt("Serbian past tense perfekat lesson"), "Поиск"),
    I("Будущее время", "Futur I: radiću, ići ću.", yt("Serbian future tense lesson futur"), "Поиск"),
    I("Произношение и ударение", "Звуки č/ć, dž/đ и сербские ударения.", yt("Serbian pronunciation accent lesson"), "Поиск"),
    I("Кириллица", "Как читается сербская кириллица.", yt("How to pronounce Serbian Cyrillic script"), "Поиск"),
    I("Learn Serbian — Lepi Iv", "Короткие уроки: глаголы, падежи, время, фразы. Есть курс A2.", yt("Learn Serbian Lepi Iv"), "Канал"),
    I("TalkIn' Serbian", "Подкаст и видео для начинающих и среднего уровня: разговорные темы, визит к врачу.", yt("TalkIn Serbian beginner"), "Канал"),
    I("Unlock your Serbian", "Две преподавательницы говорят о жизни в Сербии и языке.", yt("Unlock your Serbian"), "Канал"),
  ]),
  dict(title="Живая речь", subtitle="влоги и разговоры, как говорят на улице", items=[
    I("Liz Learns Serbian", "Австралийка, которая выучила сербский: влоги о языке и людях.", yt("Liz Learns Serbian"), "Канал"),
    I("Eloi Francuz u Srbiji", "Француз в Сербии — живой разговорный сербский.", yt("Eloi Francuz u Srbiji"), "Канал"),
    I("Уличные опросы в Белграде", "Короткие ответы прохожих — тренировка на слух.", yt("anketa na ulici Beograd"), "Поиск"),
    I("Мультфильмы на сербском", "Знакомые мультики проще понимать — хорошая тренировка слуха.", yt("crtani filmovi na srpskom"), "Поиск"),
  ]),
  dict(title="Фильмы и сериалы", subtitle="официально и бесплатно на YouTube", items=[
    I("Filmski centar Srbije", "Официальный канал Киноцентра Сербии: короткометражные, документальные и анимационные фильмы бесплатно.", yt("Filmski centar Srbije film"), "Канал"),
    I("«Smrt majke Jugovića»", "Анимация 14 минут по сербской эпической песне (канал Киноцентра).", "https://www.youtube.com/watch?v=tHJp4UdxV_k", "Видео"),
    I("«Ko to tamo peva» (1980)", "Культовая комедия целиком, официально от Centar film, с английскими субтитрами.", yt("Centar film Ko to tamo peva ceo film"), "Фильм"),
    I("«Maratonci trče počasni krug» (1982)", "Ещё одна классика Шияна и Ковачевича от Centar film.", yt("Centar film Maratonci trče počasni krug ceo film"), "Фильм"),
    I("Сериалы RTS — на RTS Planeta", "Новые сериалы RTS («Južni vetar», «Radio Mileva», «Branilac») официально смотрят на сайте RTS Planeta, а не на YouTube.", "https://rtsplaneta.rs/", "Сайт"),
  ]),
  dict(title="По темам курса", subtitle="подборки под твои направления", items=[
    I("У врача", "Фразы и диалоги на приёме.", yt("Serbian phrases at the doctor"), "Поиск"),
    I("В кафе и ресторане", "Заказ, счёт, разговор с официантом.", yt("Serbian phrases restaurant cafe"), "Поиск"),
    I("Боравак и МУП для иностранцев", "Как проходит оформление временного пребывания (по-сербски).", yt("privremeni boravak stranci MUP kako"), "Поиск"),
    I("Сербский сленг", "Bre, brate, ajde — разговорные слова и выражения.", yt("Serbian slang words explained"), "Поиск"),
  ]),
]
