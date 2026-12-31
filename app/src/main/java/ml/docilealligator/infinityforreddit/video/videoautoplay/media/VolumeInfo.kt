/*
 * Copyright (c) 2018 Nam Nguyen, nam@ene.im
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
import androidx.annotation.FloatRange

data class VolumeInfo(
    var isMute: Boolean,
    @get:FloatRange(from = 0.0, to = 1.0)
    @setparam:FloatRange(from = 0.0, to = 1.0)
    var volume: Float,
) : Parcelable {
    constructor(other: VolumeInfo) : this(other.isMute, other.volume)
    private constructor(source: Parcel) : this(source.readByte().toInt() != 0, source.readFloat())

    fun setTo(mute: Boolean, @FloatRange(from = 0.0, to = 1.0) volume: Float) {
        isMute = mute
        this.volume = volume
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeByte(if (isMute) 1 else 0)
        dest.writeFloat(volume)
    }

    override fun hashCode() = (if (isMute) 31 else 0) + if (volume == 0f) 0 else volume.toBits()
    override fun toString() = "Vol{mute=$isMute, volume=$volume}"

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<VolumeInfo> = object : Parcelable.ClassLoaderCreator<VolumeInfo> {
            override fun createFromParcel(source: Parcel, loader: ClassLoader?) = VolumeInfo(source)
            override fun createFromParcel(source: Parcel) = VolumeInfo(source)
            override fun newArray(size: Int) = arrayOfNulls<VolumeInfo>(size)
        }
    }
}
