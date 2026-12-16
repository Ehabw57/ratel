package com.example.util

object Normalization {
    fun normalize(text: String): String {
        // Remove tashkeel & tatweel
        var t = text.replace(Regex("[\\u0610-\\u061a\\u064b-\\u065f\\u0670\\u06d6-\\u06ed]"), "")
        t = t.replace(Regex("[\u0640]"), "") // tatweel
        
        // Normalize Hamza & Alif & Ta Marbuta & Ya
        t = t.replace('أ', 'ا')
             .replace('إ', 'ا')
             .replace('آ', 'ا')
             .replace('ٱ', 'ا')
             .replace('ى', 'ي')
             .replace('ة', 'ه')
             .replace('ؤ', 'و')
             .replace('ئ', 'ي')
             
        return t.trim().replace(Regex("\\s+"), " ")
    }
}
