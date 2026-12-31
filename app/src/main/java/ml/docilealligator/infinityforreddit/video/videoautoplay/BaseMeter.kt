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

package ml.docilealligator.infinityforreddit.video.videoautoplay

import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.upstream.BandwidthMeter

@UnstableApi
class BaseMeter<T : BandwidthMeter>(bandwidthMeter: T) :
    BandwidthMeter by bandwidthMeter,
    TransferListener by ToroUtil.checkNotNull(bandwidthMeter.transferListener) {

    @Deprecated("The meter supplies its own transfer listener", ReplaceWith("BaseMeter(bandwidthMeter)"))
    constructor(bandwidthMeter: T, transferListener: TransferListener) : this(bandwidthMeter)
}
