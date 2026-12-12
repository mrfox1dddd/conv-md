package pw.shitcode.convmd

private val CT = IntArray(256) { n -> var c = n; repeat(8) { c = if (c and 1 != 0) 0xEDB88320.toInt() xor (c ushr 1) else c ushr 1 }; c }
private fun crc(d: ByteArray): Int { var c = -1; for (b in d) c = CT[(c xor b.toInt()) and 255] xor (c ushr 8); return c.inv() }

private class W {
    private var a = ByteArray(1024); var n = 0
    fun b(v: ByteArray) { if (n + v.size > a.size) a = a.copyOf(maxOf(a.size * 2, n + v.size)); v.copyInto(a, n); n += v.size }
    fun u16(v: Int) = b(byteArrayOf(v.toByte(), (v shr 8).toByte()))
    fun u32(v: Int) = b(byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte()))
    fun bytes() = a.copyOf(n)
}

fun zip(list: List<Pair<String, ByteArray>>): ByteArray {
    val z = W(); val cen = W()
    for ((name, d) in list) {
        val n = name.encodeToByteArray(); val c = crc(d); val off = z.n
        z.u32(0x04034b50); z.u16(20); z.u16(0x800); z.u16(0); z.u16(0); z.u16(0)
        z.u32(c); z.u32(d.size); z.u32(d.size); z.u16(n.size); z.u16(0); z.b(n); z.b(d)
        cen.u32(0x02014b50); cen.u16(20); cen.u16(20); cen.u16(0x800); cen.u16(0); cen.u16(0); cen.u16(0)
        cen.u32(c); cen.u32(d.size); cen.u32(d.size); cen.u16(n.size)
        cen.u16(0); cen.u16(0); cen.u16(0); cen.u16(0); cen.u32(0); cen.u32(off); cen.b(n)
    }
    val start = z.n; val cd = cen.bytes(); z.b(cd)
    z.u32(0x06054b50); z.u16(0); z.u16(0); z.u16(list.size); z.u16(list.size); z.u32(cd.size); z.u32(start); z.u16(0)
    return z.bytes()
}
