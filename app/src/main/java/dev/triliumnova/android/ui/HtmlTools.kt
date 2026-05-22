package dev.triliumnova.android.ui

import dev.triliumnova.android.data.model.TriliumSession

fun buildReadableHtml(rawHtml: String, session: TriliumSession): String {
    val normalized = rawHtml
        .sanitizeNoteHtml()
        .rewriteAttachmentUrls(session)
    return """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <style>
            :root { color-scheme: light dark; }
            body {
              margin: 0;
              padding: 20px;
              font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
              font-size: 16px;
              line-height: 1.65;
              background: transparent;
              color: #1f2937;
            }
            img, video { max-width: 100%; height: auto; border-radius: 8px; }
            table { border-collapse: collapse; width: 100%; overflow-x: auto; display: block; }
            th, td { border: 1px solid #d8dee8; padding: 8px; }
            blockquote { margin: 12px 0; padding-left: 14px; border-left: 3px solid #6d7dfc; color: #4b5563; }
            code, pre { background: #eef2f7; border-radius: 6px; }
            pre { padding: 12px; overflow-x: auto; }
            a { color: #3658d8; }
            @media (prefers-color-scheme: dark) {
              body { color: #e5e7eb; }
              th, td { border-color: #3b4250; }
              blockquote { color: #cbd5e1; }
              code, pre { background: #1f2937; }
              a { color: #a8b4ff; }
            }
          </style>
        </head>
        <body>$normalized</body>
        </html>
    """.trimIndent()
}

fun buildEditableHtml(rawHtml: String, session: TriliumSession): String {
    val readable = buildReadableHtml(rawHtml, session)
    val editableScript = """
        <script>
          document.addEventListener('DOMContentLoaded', function () {
            document.body.setAttribute('contenteditable', 'true');
            document.body.style.outline = 'none';
          });
          window.TriliumNova = {
            getHtml: function () { return document.body.innerHTML; },
            setBold: function () { document.execCommand('bold', false, null); },
            setItalic: function () { document.execCommand('italic', false, null); },
            insertTodo: function () { document.execCommand('insertHTML', false, '<ul class="todo-list"><li>[ ] </li></ul>'); },
            insertHeading: function () { document.execCommand('formatBlock', false, 'h2'); }
          };
        </script>
    """.trimIndent()
    return readable.replace("</body>", "$editableScript</body>")
}

fun String.rewriteAttachmentUrls(session: TriliumSession): String {
    val base = session.serverUrl.trimEnd('/')
    return replace(Regex("""(?i)(\s(?:src|href)=["'])(/?api/attachments/)([A-Za-z0-9_-]+)(?:/image/[^"']*)?(["'])""")) {
        "${it.groupValues[1]}$base/etapi/attachments/${it.groupValues[3]}/content${it.groupValues[4]}"
    }.replace(Regex("""(?i)(\s(?:src|href)=["'])(attachments/)([A-Za-z0-9_-]+)(?:/image/[^"']*)?(["'])""")) {
        "${it.groupValues[1]}$base/etapi/attachments/${it.groupValues[3]}/content${it.groupValues[4]}"
    }
}

private fun String.sanitizeNoteHtml(): String =
    replace(Regex("""(?is)<script\b[^>]*>.*?</script>"""), "")
        .replace(Regex("""(?is)<iframe\b[^>]*>.*?</iframe>"""), "")
        .replace(Regex("""(?is)<object\b[^>]*>.*?</object>"""), "")
        .replace(Regex("""(?is)<embed\b[^>]*>.*?</embed>"""), "")
        .replace(Regex("""(?i)\s+on[a-z]+\s*=\s*"[^"]*""""), "")
        .replace(Regex("""(?i)\s+on[a-z]+\s*=\s*'[^']*'"""), "")
        .replace(Regex("""(?i)\s+on[a-z]+\s*=\s*[^\s>]+"""), "")
        .replace(Regex("""(?i)(href|src)\s*=\s*(['"])\s*javascript:[^'"]*\2"""), "$1=\"#\"")
