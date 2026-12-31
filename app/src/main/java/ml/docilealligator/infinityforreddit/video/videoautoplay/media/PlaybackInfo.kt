/*
 * Copyright (c) 2017 Nam Nguyen, nam@ene.im
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ml.docilealligator.infinityforreddit.video.videoautoplay.media

import android.os.Parcel
import android.os.Parcelable

open class PlaybackInfo(
    var resumeWindow: Int,
    var resumePosition: Long,
    var volumeInfo: VolumeInfo,
) : Parcelable {
    constructor() : this(INDEX_UNSET, TIME_UNSET)
    constructor(window: Int, position: Long) : this(window, position, VolumeInfo(false, 1f))
    constructor(other: PlaybackInfo) : this(other.resumeWindow, other.resumePosition, other.volumeInfo)

    @Suppress("DEPRECATION")
    protected constructor(source: Parcel) : this(
        source.readInt(),
        source.readLong(),
        source.readParcelable<VolumeInfo>(VolumeInfo::class.java.classLoader) ?: VolumeInfo(false, 1f),
    )

    fun reset() {
        resumeWindow = INDEX_UNSET
        resumePosition = TIME_UNSET
        volumeInfo = VolumeInfo(false, 1f)
    }

    override fun toString() = if (this === SCRAP) "Info:SCRAP" else
        "Info{window=$resumeWindow, position=$resumePosition, volume=$volumeInfo}"

    // Volume changes do not invalidate the cached resume point.
    override fun equals(other: Any?) = other is PlaybackInfo &&
        resumeWindow == other.resumeWindow && resumePosition == other.resumePosition

    override fun hashCode() = 31 * resumeWindow + resumePosition.hashCode()
    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeInt(resumeWindow)
        dest.writeLong(resumePosition)
        dest.writeParcelable(volumeInfo, flags)
    }

    companion object {
        const val TIME_UNSET = Long.MIN_VALUE + 1
        const val INDEX_UNSET = -1
        @JvmField val SCRAP = PlaybackInfo()

        @JvmField
        val CREATOR: Parcelable.Creator<PlaybackInfo> = object : Parcelable.Creator<PlaybackInfo> {
            override fun createFromParcel(source: Parcel) = PlaybackInfo(source)
            override fun newArray(size: Int) = arrayOfNulls<PlaybackInfo>(size)
        }
    }
}
