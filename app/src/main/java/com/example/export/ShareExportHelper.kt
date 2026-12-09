package com.example.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.TextFormatters
import com.example.data.db.InventoryEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ShareExportHelper {

    fun copyPlainText(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun copyHtmlTable(context: Context, label: String, plainText: String, html: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newHtmlText(label, plainText, html))
    }

    fun shareTextViaAndroidMenu(context: Context, text: String, subject: String? = null) {
        copyPlainText(context, subject ?: "Refacciones MD", text)
        sharePlainTextChooser(context, text, subject)
    }

    fun shareTextToWhatsApp(context: Context, text: String, specificPhone: String? = null) {
        shareTextViaAndroidMenu(context, text)
    }

    fun sharePlainTextChooser(context: Context, text: String, subject: String? = null) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (!subject.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        val chooser = Intent.createChooser(sendIntent, "Compartir desde MD SUITE MCL V5.0").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun sendEmail(context: Context, to: String, subject: String, body: String) {
        copyPlainText(context, subject, "Asunto: $subject\n\n$body")
        val mailto = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(to)}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(mailto) }
            .onFailure { sharePlainTextChooser(context, body, subject) }
    }

    fun shareBitmapPng(context: Context, bitmap: Bitmap, fileBaseName: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileBaseName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(42).ifEmpty { "RefaccionesMD" }
        val file = File(dir, "${safeName}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        shareCachedFile(context, file, "image/png", "Compartir Imagen · Refacciones MD")
    }

    fun shareMultipleBitmapsPng(context: Context, bitmaps: List<Bitmap>, fileBaseName: String) {
        if (bitmaps.isEmpty()) return
        if (bitmaps.size == 1) {
            shareBitmapPng(context, bitmaps.first(), fileBaseName)
            return
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeBase = fileBaseName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(36).ifEmpty { "RefaccionesMD" }
        val uris = ArrayList<Uri>(bitmaps.size)
        bitmaps.forEachIndexed { idx, bmp ->
            val file = File(dir, "${safeBase}_P${idx + 1}.png")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            uris.add(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file))
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/png"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Compartir ${bitmaps.size} Imágenes · Refacciones MD").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    /**
     * Generates a crisp native multi-page Android PDF from one or more rendered Bitmaps
     * without requiring internet or external WebView print services.
     */
    fun buildPdfBytesFromBitmaps(bitmaps: List<Bitmap>): ByteArray {
        val pdf = PdfDocument()
        val pageWidthPt = 595 // A4 width in points (72 dpi)
        val marginPt = 18f
        val printableW = pageWidthPt - marginPt * 2f

        try {
            bitmaps.forEachIndexed { idx, bmp ->
                val aspect = bmp.height.toFloat() / bmp.width.coerceAtLeast(1).toFloat()
                val drawH = printableW * aspect
                val pageHeightPt = (drawH + marginPt * 2f).toInt().coerceIn(420, 4000)

                val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, idx + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val src = Rect(0, 0, bmp.width, bmp.height)
                val dst = RectF(marginPt, marginPt, marginPt + printableW, marginPt + drawH)
                canvas.drawBitmap(bmp, src, dst, null)
                pdf.finishPage(page)
            }
            val out = ByteArrayOutputStream()
            pdf.writeTo(out)
            return out.toByteArray()
        } finally {
            pdf.close()
        }
    }

    fun sharePdfFromBitmaps(context: Context, bitmaps: List<Bitmap>, fileBaseName: String) {
        if (bitmaps.isEmpty()) return
        val bytes = buildPdfBytesFromBitmaps(bitmaps)
        val safeName = fileBaseName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(42).ifEmpty { "Reporte_RefaccionesMD" }
        shareBytesFile(
            context = context,
            bytes = bytes,
            fileName = "${safeName}.pdf",
            mimeType = "application/pdf",
            chooserTitle = "Compartir PDF · Refacciones MD"
        )
    }

    fun shareBytesFile(context: Context, bytes: ByteArray, fileName: String, mimeType: String, chooserTitle: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._\\-]"), "_")
        val file = File(dir, safeName)
        file.writeBytes(bytes)
        shareCachedFile(context, file, mimeType, chooserTitle)
    }

    private fun shareCachedFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    /**
     * Generates a hardened, XSS-safe, 100% self-contained V5.0 public HTML catalog for Refacciones MD
     * (shows ONLY availability, zero prices, zero exact stock, interactive WhatsApp cart to 9616996331,
     * optional comments, ACT stamp, and offline Canvas PNG order card export).
     */
    fun buildStandalonePublicHtml(inventory: List<InventoryEntity>, actStamp: String): String {
        val jsonRows = inventory.joinToString(",") { item ->
            val availFlag = if (item.available > 1) 2 else 0
            "[${jsonStr(item.code)},${jsonStr(item.description)},$availFlag]"
        }
        val actText = TextFormatters.escapeHtml(if (actStamp.isNotBlank()) "ACT: $actStamp" else "ACT: No Actualizado")
        return """<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, viewport-fit=cover" />
<title>Consulta de Disponibilidad · Refacciones MD</title>
<style>
:root{--bg:#eef2f7;--surface:#ffffff;--surface-2:#f6f8fb;--navy:#091e3a;--blue:#0b5ed7;--text:#10223b;--muted:#5a6e89;--line:#d8e2ee;--green:#16a34a;--green-bg:#dcfce7;--amber:#92400e;--amber-bg:#fef3c7;--red:#dc2626;--radius:15px}
*{box-sizing:border-box}body{margin:0;font-family:system-ui,-apple-system,sans-serif;background:var(--bg);color:var(--text);padding-bottom:32px}
.topbar{background:var(--navy);color:#fff;padding:14px 16px;display:flex;align-items:center;gap:10px}
.logo{width:38px;height:38px;border-radius:11px;background:linear-gradient(135deg,#0b5ed7,#00b4d8);display:grid;place-items:center;font-weight:800;font-size:18px}
.container{max-width:760px;margin:0 auto;padding:14px}
.card{background:var(--surface);border:1px solid var(--line);border-left:6px solid var(--blue);border-radius:var(--radius);padding:16px;margin-bottom:14px}
.item{background:var(--surface-2);border:1px solid var(--line);border-radius:12px;padding:12px;margin-bottom:10px}
.badge{font-size:11.5px;font-weight:700;padding:3px 9px;border-radius:999px;display:inline-block}
.ok{background:var(--green-bg);color:var(--green)}.warn{background:var(--amber-bg);color:var(--amber)}
input,textarea{width:100%;background:var(--surface-2);border:1.5px solid var(--line);border-radius:12px;padding:11px 13px;font:inherit;font-size:15px}
.btn{display:inline-flex;align-items:center;justify-content:center;width:100%;min-height:46px;padding:10px 14px;border-radius:12px;border:0;font:inherit;font-weight:700;cursor:pointer;text-decoration:none}
.btn-primary{background:var(--blue);color:#fff}.btn-success{background:#16a34a;color:#fff}.btn-sec{background:var(--surface-2);color:var(--text);border:1.5px solid var(--line)}
.row{display:grid;grid-template-columns:1fr 1fr;gap:8px}
.doc-row{display:flex;justify-content:space-between;align-items:center;padding:8px 0;border-top:1px solid var(--line);gap:8px}
</style>
</head>
<body>
<header class="topbar"><div class="logo">MD</div><div><div style="font-weight:800;font-size:18px">CONSULTA DE DISPONIBILIDAD</div><div style="font-size:12px;color:#93c5fd">Refacciones MD · $actText</div></div></header>
<main class="container">
  <div class="card">
    <label style="display:block;font-size:12px;font-weight:700;color:var(--muted);margin-bottom:6px">BUSCAR CÓDIGO O REFACCIÓN</label>
    <input id="q" type="search" placeholder="Ej. 01170111, balero, reten, foco..." oninput="buscar()">
  </div>
  <div id="res"></div>
  <div class="card">
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px">
      <h3 style="margin:0;font-size:17px">LISTADO DE PIEZAS REQUERIDAS</h3>
      <button class="btn btn-sec" style="width:auto;min-height:34px;padding:4px 10px;font-size:12.5px" type="button" id="clearBtn">Limpiar</button>
    </div>
    <div id="cartBox" style="color:var(--muted);font-size:13.5px">Aún no has agregado piezas a tu listado.</div>
    <div class="row" style="margin-top:12px">
      <div><label style="font-size:11.5px;font-weight:700;color:var(--muted)">TU NOMBRE</label><input id="cname" type="text" placeholder="Nombre completo" oninput="updateWa()"></div>
      <div><label style="font-size:11.5px;font-weight:700;color:var(--muted)">NÚMERO DE CONTACTO</label><input id="cphone" type="tel" placeholder="Ej. 9611234567" oninput="updateWa()"></div>
    </div>
    <div style="margin-top:10px"><label style="font-size:11.5px;font-weight:700;color:var(--muted)">COMENTARIOS (OPCIONAL)</label><textarea id="ccomments" style="min-height:66px" placeholder="Notas adicionales, modelo de moto o urgencia..." oninput="updateWa()"></textarea></div>
    <div style="margin-top:10px"><label style="font-size:11.5px;font-weight:700;color:var(--muted)">RESUMEN DEL LISTADO</label><textarea id="prev" readonly style="min-height:130px;font-family:monospace;font-size:13px"></textarea></div>
    <div style="text-align:center;color:var(--muted);font-size:12px;font-weight:700;margin:8px 0">$actText</div>
    <div class="row">
      <button class="btn btn-sec" type="button" id="imgBtn">Descargar Imagen</button>
      <a id="waBtn" class="btn btn-success" href="https://api.whatsapp.com/send?phone=5219616996331" target="_blank" rel="noopener noreferrer">Enviar WhatsApp</a>
    </div>
  </div>
</main>
<script>
const EX = [$jsonRows];
const ACT_LABEL = ${jsonStr(if (actStamp.isNotBlank()) "ACT: $actStamp" else "ACT: No Actualizado")};
const cart = new Map();
const norm = s => String(s||'').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'').trim();
function buscar(){
  const q = norm(document.getElementById('q').value);
  const out = document.getElementById('res');
  out.textContent = '';
  if(!q) return;
  const m = EX.filter(r=>norm(r[0]).includes(q)||norm(r[1]).includes(q)).slice(0,30);
  if(!m.length){
    const d=document.createElement('div'); d.className='card'; d.style.textAlign='center'; d.textContent='Sin coincidencias'; out.appendChild(d); return;
  }
  m.forEach(r=>{
    const ok = Number(r[2])>1;
    const card = document.createElement('div'); card.className='item';
    const top = document.createElement('div');
    const codeSpan = document.createElement('span'); codeSpan.style.fontFamily='monospace'; codeSpan.style.fontWeight='700'; codeSpan.style.color='var(--blue)'; codeSpan.textContent=r[0]+' ';
    const badge = document.createElement('span'); badge.className='badge '+(ok?'ok':'warn'); badge.textContent=ok?'DISPONIBLE':'NO DISPONIBLE POR EL MOMENTO';
    top.appendChild(codeSpan); top.appendChild(badge);
    const title = document.createElement('div'); title.style.fontWeight='700'; title.style.margin='4px 0'; title.textContent=r[1];
    const bar = document.createElement('div'); bar.style.display='flex'; bar.style.gap='8px'; bar.style.marginTop='8px';
    const inp = document.createElement('input'); inp.type='number'; inp.min='1'; inp.value='1'; inp.style.width='82px'; inp.style.textAlign='center';
    const btn = document.createElement('button'); btn.className='btn btn-primary'; btn.style.minHeight='40px'; btn.type='button'; btn.textContent='+ Sumar al Listado';
    btn.addEventListener('click', ()=>{
      const qty = Math.max(1, parseInt(inp.value||'1',10)||1);
      const cur = cart.get(r[0]);
      cart.set(r[0], {c:r[0], d:r[1], q:(cur?cur.q:0)+qty, ok});
      renderCart();
    });
    bar.appendChild(inp); bar.appendChild(btn);
    card.appendChild(top); card.appendChild(title); card.appendChild(bar);
    out.appendChild(card);
  });
}
function renderCart(){
  const b = document.getElementById('cartBox');
  b.textContent = '';
  if(!cart.size){ b.textContent='Aún no has agregado piezas a tu listado.'; updateWa(); return; }
  cart.forEach(x=>{
    const row = document.createElement('div'); row.className='doc-row';
    const left = document.createElement('div');
    const strong = document.createElement('b'); strong.textContent=x.c;
    left.appendChild(strong); left.appendChild(document.createTextNode(' · '+x.d));
    const sub = document.createElement('div'); sub.style.fontSize='12px'; sub.style.color='var(--muted)'; sub.textContent=x.ok?'Disponible':'No disponible por el momento';
    left.appendChild(sub);
    const ctrls = document.createElement('div'); ctrls.style.display='flex'; ctrls.style.alignItems='center'; ctrls.style.gap='6px';
    const mBtn = document.createElement('button'); mBtn.className='btn btn-sec'; mBtn.style.cssText='width:32px;min-height:32px;padding:0'; mBtn.textContent='-';
    mBtn.addEventListener('click', ()=>{ if(x.q<=1) cart.delete(x.c); else x.q--; renderCart(); });
    const qLbl = document.createElement('b'); qLbl.textContent=String(x.q);
    const pBtn = document.createElement('button'); pBtn.className='btn btn-sec'; pBtn.style.cssText='width:32px;min-height:32px;padding:0'; pBtn.textContent='+';
    pBtn.addEventListener('click', ()=>{ x.q++; renderCart(); });
    ctrls.appendChild(mBtn); ctrls.appendChild(qLbl); ctrls.appendChild(pBtn);
    row.appendChild(left); row.appendChild(ctrls); b.appendChild(row);
  });
  updateWa();
}
function updateWa(){
  const n = document.getElementById('cname').value.trim();
  const p = document.getElementById('cphone').value.trim();
  const cm = document.getElementById('ccomments').value.trim();
  const ts = new Date().toLocaleString('es-MX');
  const items = Array.from(cart.values());
  const lines = [
    '*Solicitud de Refacciones - Refacciones MD*',
    'Fecha y hora de solicitud: ' + ts,
    ...(n?['Nombre: '+n]:[]),
    ...(p?['Contacto: '+p]:[]),
    '',
    ...(items.length?items.map((x,i)=>(i+1)+'. Código: *'+x.c+'* · '+x.d+' | Cant: *'+x.q+'* | '+(x.ok?'Disponible':'No disponible por el momento')):['(Sin piezas agregadas)']),
    ...(cm?['', 'Comentarios: '+cm]:[]),
    '',
    ACT_LABEL
  ];
  const txt = lines.join('\n');
  document.getElementById('prev').value = txt;
  document.getElementById('waBtn').href = 'https://api.whatsapp.com/send?phone=5219616996331&text=' + encodeURIComponent(txt);
}
document.getElementById('imgBtn').addEventListener('click', ()=>{
  if(!cart.size){ alert('Agrega al menos una pieza'); return; }
  const items = Array.from(cart.values());
  const canvas = document.createElement('canvas');
  const w = 480, h = 150 + items.length * 52 + 34;
  canvas.width = w*2; canvas.height = h*2;
  const ctx = canvas.getContext('2d'); ctx.scale(2,2);
  ctx.fillStyle='#eef2f7'; ctx.fillRect(0,0,w,h);
  ctx.fillStyle='#091e3a'; ctx.fillRect(0,0,w,70);
  ctx.fillStyle='#38bdf8'; ctx.font='bold 11px sans-serif'; ctx.fillText('CONSULTA DE DISPONIBILIDAD · REFACCIONES MD',16,24);
  ctx.fillStyle='#ffffff'; ctx.font='bold 17px sans-serif'; ctx.fillText('Solicitud de Refacciones',16,50);
  let y = 84;
  items.forEach((x,i)=>{
    ctx.fillStyle='#ffffff'; ctx.fillRect(14,y,w-28,46);
    ctx.fillStyle='#0b5ed7'; ctx.font='bold 12px monospace'; ctx.fillText((i+1)+'. '+x.c,22,y+18);
    ctx.fillStyle=x.ok?'#15803d':'#92400e'; ctx.textAlign='right'; ctx.font='bold 11px sans-serif';
    ctx.fillText(x.q+' pza · '+(x.ok?'DISPONIBLE':'NO DISPONIBLE'),w-22,y+18); ctx.textAlign='left';
    ctx.fillStyle='#10223b'; ctx.font='11px sans-serif'; ctx.fillText(String(x.d||'').slice(0,48),22,y+36);
    y+=52;
  });
  ctx.fillStyle='#5a6e89'; ctx.textAlign='center'; ctx.font='bold 10px sans-serif'; ctx.fillText(ACT_LABEL, w/2, h-12);
  const a=document.createElement('a'); a.href=canvas.toDataURL('image/png'); a.download='Solicitud_Refacciones_MD.png'; a.click();
});
document.getElementById('clearBtn').addEventListener('click', ()=>{ cart.clear(); renderCart(); });
document.getElementById('waBtn').addEventListener('click', (e)=>{ if(!cart.size){ alert('Agrega al menos una pieza'); e.preventDefault(); } else updateWa(); });
updateWa();
</script>
</body>
</html>"""
    }

    private fun jsonStr(raw: String): String {
        val sb = StringBuilder(raw.length + 2).append('"')
        for (ch in raw) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '<' -> sb.append("\\u003C")
                '>' -> sb.append("\\u003E")
                '&' -> sb.append("\\u0026")
                else -> sb.append(ch)
            }
        }
        return sb.append('"').toString()
    }
}
