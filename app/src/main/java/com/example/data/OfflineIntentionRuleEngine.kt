package com.example.data

import com.example.model.Ghazal
import com.example.model.IntentionTopic

/**
 * Local, 100% offline rule engine that synthesizes a tailored Persian guidance note
 * for each of the four user intentions based on the ghazal's specific metadata and theme key.
 */
object OfflineIntentionRuleEngine {

    fun buildIntentionNote(ghazal: Ghazal, topic: IntentionTopic): String {
        val specificNote = ghazal.intentionNotes[topic.id]?.trim()
        if (!specificNote.isNullOrEmpty()) {
            return specificNote
        }

        val themePrefix = when (ghazal.themeKey) {
            "hope_renewal" -> "در حال‌وهوای بشارت و بازگشت امیدِ این غزل، "
            "perseverance" -> "با تکیه بر پیام پایداری و شکیباییِ این غزل، "
            "inner_treasure" -> "مطابق نگاه خودآگاهانه و درون‌نگرِ این غزل، "
            "authenticity" -> "بر پایهٔ پیام صداقت و پرهیز از ظاهرنگری در این غزل، "
            "companionship" -> "همسو با فضای همدلی و مهرورزی در این غزل، "
            else -> "بر اساس مضمون آرامش‌بخش و روشنِ این غزل، "
        }

        val topicGuidance = when (topic) {
            IntentionTopic.CAREER ->
                "مسیر شغلی و چشم‌انداز سال‌های پیشِ رویت—به‌ویژه آرامش و امنیت دوران بازنشستگی—نیازمند گام‌های سنجیده و پیوسته است. از تغییرات یا دشواری‌های مقطعی دلسرد نشو؛ تجربه و اصالت کاری تو سرمایهٔ اصلی‌ات است و با برنامه‌ریزی آرام و دوراندیشانه، نتیجهٔ ماندگار و آبرومندانه‌ای رقم خواهد خورد."

            IntentionTopic.FINANCE ->
                "در تصمیم‌های مالی و اقتصادی این روزها، شتاب‌زدگی و پیروی از هیجان اطرافیان به صلاح تو نیست. بهتر است با تدبیر، قناعت هوشمندانه و حفظ تعادل میان ریسک و امنیت پیش بروی؛ گشایش مالی پایدار زمانی رخ می‌دهد که آرامش فکری خود را فدای سودهای زودگذر نکنی."

            IntentionTopic.FAMILY ->
                "در روابط خانوادگی و عاطفی، نرمی گفتار، شنیدنِ بی‌قضاوت و وفاداری به پیوندهای عمیق گره‌گشاست. اگر دلخوری یا فاصله‌ای پیش آمده، با صبوری و پیش‌قدم شدن در مهرورزی، فضای خانه دوباره گرم و صمیمی می‌شود و کدورت‌ها جای خود را به اعتماد می‌دهند."

            IntentionTopic.SPIRITUAL ->
                "دل تو بیش از هر چیز به خلوتی صادقانه، حس نزدیکی و گفت‌وگوی صمیمی با پروردگار نیاز دارد. از هیاهو و مقایسه‌های بیرونی کمی فاصله بگیر؛ هرگاه با محبت، اعتماد و فروتنی دل به رحمت الهی بسپاری، آرامش و روشنی درونت جان تازه‌ای می‌گیرد."
        }

        return themePrefix + topicGuidance
    }
}
