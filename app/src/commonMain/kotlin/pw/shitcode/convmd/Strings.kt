package pw.shitcode.convmd

class S(
    val dropT: String, val dropS: String, val priv: String, val all: String, val quality: String,
    val add: String, val clear: String, val dlall: String, val go: String, val to: String,
    val busy: String, val fail: String, val unsup: String, val ready: String,
    val g: Map<Cat, String>, val units: List<String>, val noFfmpeg: String,
    val files: (Int) -> String,
)

val RU = S(
    "Нажмите, чтобы выбрать файлы",
    "Картинки, аудио, видео и MD/HTML/TXT конвертируются на устройстве.",
    "Файлы обрабатываются на устройстве и никуда не загружаются.",
    "Конвертировать всё в", "Качество для JPG и WebP",
    "Добавить", "Очистить", "Скачать всё", "Конвертировать", "в", "Конвертация", "Ошибка",
    "тип не поддерживается", "готово",
    mapOf(Cat.Image to "Изображения", Cat.Doc to "Документы", Cat.Audio to "Аудио", Cat.Video to "Видео"),
    listOf("Б", "КБ", "МБ"), "ffmpeg не найден",
    { n -> val a = n % 10; val b = n % 100
        "$n " + if (a == 1 && b != 11) "файл" else if (a in 2..4 && (b < 10 || b >= 20)) "файла" else "файлов" },
)
val EN = S(
    "Click to choose files",
    "Images, audio, video and MD/HTML/TXT convert on your device.",
    "Files are processed on your device and are not uploaded anywhere.",
    "Convert all to", "Quality for JPG and WebP",
    "Add", "Clear", "Download all", "Convert", "to", "Converting", "Failed",
    "unsupported type", "ready",
    mapOf(Cat.Image to "Images", Cat.Doc to "Documents", Cat.Audio to "Audio", Cat.Video to "Video"),
    listOf("B", "KB", "MB"), "ffmpeg not found",
    { n -> "$n " + if (n == 1) "file" else "files" },
)
