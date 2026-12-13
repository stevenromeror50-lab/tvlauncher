package com.brayan.launcher

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

/** Mini servidor que vive solo mientras la pantalla "Añadir fondo" está abierta. */
class UploadServer(private val dir: File, private val onSaved: () -> Unit) : NanoHTTPD(8080) {

    override fun serve(session: NanoHTTPD.IHTTPSession): NanoHTTPD.Response {
        if (session.method == NanoHTTPD.Method.POST && session.uri == "/upload") {
            return try {
                val files = HashMap<String, String>()
                session.parseBody(files)
                val tmp = files["foto"]
                    ?: return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "sin archivo")
                val out = File(dir, "u_" + System.currentTimeMillis() + ".jpg")
                File(tmp).copyTo(out, overwrite = true)
                onSaved()
                NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, "text/plain", "ok")
            } catch (e: Exception) {
                NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.INTERNAL_ERROR, "text/plain", e.message ?: "error")
            }
        }
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, "text/html; charset=utf-8", PAGE)
    }

    companion object {
        private const val PAGE = """<!doctype html>
<html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Fondos para Brayan TV</title>
<style>
body{margin:0;font-family:system-ui,sans-serif;background:#0b1020;color:#f4f6fb;display:flex;min-height:100vh;align-items:center;justify-content:center}
main{width:min(92vw,420px);text-align:center}
h1{font-size:26px;margin:0 0 8px}p{color:#b4bacb;margin:0 0 22px}
label{display:block;padding:18px;border-radius:18px;background:#1f8bff;font-weight:700;font-size:18px}
input{display:none}#s{margin-top:20px;font-size:16px;min-height:24px}
</style></head><body><main>
<h1>Fondos para tu TV</h1><p>Elige una o varias fotos de tu galería.</p>
<label for="f">Elegir fotos</label><input id="f" type="file" accept="image/*" multiple>
<div id="s"></div></main>
<script>
var f=document.getElementById('f'),s=document.getElementById('s');
f.addEventListener('change',async function(){
  var list=Array.prototype.slice.call(f.files),ok=0;
  for(var i=0;i<list.length;i++){
    s.textContent='Enviando '+(i+1)+' de '+list.length+'...';
    try{
      var bmp=await createImageBitmap(list[i]);
      var k=Math.min(1,2560/Math.max(bmp.width,bmp.height));
      var c=document.createElement('canvas');c.width=Math.round(bmp.width*k);c.height=Math.round(bmp.height*k);
      c.getContext('2d').drawImage(bmp,0,0,c.width,c.height);
      var blob=await new Promise(function(r){c.toBlob(r,'image/jpeg',0.88)});
      var fd=new FormData();fd.append('foto',blob,'foto.jpg');
      var r=await fetch('/upload',{method:'POST',body:fd});
      if(r.ok)ok++;
    }catch(e){}
  }
  s.textContent=ok+' de '+list.length+' fotos enviadas al TV.';
});
</script></body></html>"""
    }
}

fun localIp(): String? = try {
    NetworkInterface.getNetworkInterfaces().toList()
        .flatMap { it.inetAddresses.toList() }
        .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
        ?.hostAddress
} catch (e: Exception) {
    null
}

fun qrBitmap(text: String, size: Int = 512): Bitmap {
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) for (y in 0 until size) bmp.setPixel(x, y, if (m.get(x, y)) Color.BLACK else Color.WHITE)
    return bmp
}
