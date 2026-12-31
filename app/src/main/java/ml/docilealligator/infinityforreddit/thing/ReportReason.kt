package ml.docilealligator.infinityforreddit.thing

import android.content.Context
import android.os.Parcel
import android.os.Parcelable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.subreddit.Rule

class ReportReason(val reportReason: String, val reasonType: String) : Parcelable {
    var isSelected = false

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
    ) {
        isSelected = source.readByte().toInt() != 0
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(reportReason)
        dest.writeString(reasonType)
        dest.writeByte(if (isSelected) 1 else 0)
    }

    companion object {
        const val REASON_TYPE_SITE_REASON = "site_reason"
        const val REASON_TYPE_RULE_REASON = "rule_reason"
        const val REASON_TYPE_OTHER_REASON = "other_reason"
        const val REASON_SITE_REASON_SELECTED = "site_reason_selected"
        const val REASON_RULE_REASON_SELECTED = "rule_reason_selected"
        const val REASON_OTHER = "other"

        @JvmStatic
        fun getGeneralReasons(context: Context): ArrayList<ReportReason> = listOf(
            R.string.report_reason_general_spam,
            R.string.report_reason_general_copyright_issue,
            R.string.report_reason_general_child_pornography,
            R.string.report_reason_general_abusive_content,
        ).mapTo(ArrayList()) { ReportReason(context.getString(it), REASON_TYPE_SITE_REASON) }

        @JvmStatic
        fun convertRulesToReasons(rules: ArrayList<Rule>): ArrayList<ReportReason> =
            rules.mapTo(ArrayList()) { ReportReason(it.shortName, REASON_TYPE_RULE_REASON) }

        @JvmField
        val CREATOR = object : Parcelable.Creator<ReportReason> {
            override fun createFromParcel(source: Parcel) = ReportReason(source)
            override fun newArray(size: Int): Array<ReportReason?> = arrayOfNulls(size)
        }
    }
}
