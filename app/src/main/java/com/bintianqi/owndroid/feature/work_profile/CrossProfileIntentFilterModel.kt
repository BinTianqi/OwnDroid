package com.bintianqi.owndroid.feature.work_profile

import android.content.Intent
import android.provider.AlarmClock
import android.provider.MediaStore
import com.bintianqi.owndroid.R
import kotlinx.serialization.Serializable

@Serializable
data class IntentFilterOptions(
    val actions: List<String>,
    val categories: List<String>,
    val mimeTypes: List<String>,
)

/** Represents a row in database table `cpif` */
@Serializable
data class IntentFilterEntry(
    val id: Long,
    val options: IntentFilterOptions,
    val time: Long,
    val emptyMime: Boolean,
    val direction: Int, // 1: private to work, 2: work to private, 3: both
    val enabled: Boolean = true
)

val directionTextMap = mapOf(
    1 to R.string.personal_to_work,
    2 to R.string.work_to_personal,
    3 to R.string.both_direction
)

class IntentFilterPreset(
    val name: Int, val icon: Int,
    val action: String, val category: String = "", val mimeType: String = ""
)

val crossProfileIntentFilterPresets = listOf(
    IntentFilterPreset(R.string.open_file, R.drawable.visibility_fill0, Intent.ACTION_VIEW, Intent.CATEGORY_DEFAULT, "*/*"),
    IntentFilterPreset(R.string.share, R.drawable.share_fill0, Intent.ACTION_SEND, Intent.CATEGORY_DEFAULT, "*/*"),
    IntentFilterPreset(R.string.share_multiple, R.drawable.share_fill0, Intent.ACTION_SEND_MULTIPLE),
    IntentFilterPreset(R.string.edit, R.drawable.edit_fill0, Intent.ACTION_EDIT, Intent.CATEGORY_DEFAULT, "*/*"),
    IntentFilterPreset(R.string.get_content, R.drawable.file_open_fill0, Intent.ACTION_GET_CONTENT, Intent.CATEGORY_DEFAULT, "*/*"),
    IntentFilterPreset(R.string.send, R.drawable.send_fill0, Intent.ACTION_SEND),
    IntentFilterPreset(R.string.send_to, R.drawable.send_fill0, Intent.ACTION_SENDTO),
    IntentFilterPreset(R.string.send_multiple, R.drawable.send_fill0, Intent.ACTION_SEND_MULTIPLE),
    IntentFilterPreset(R.string.pick, R.drawable.file_open_fill0, Intent.ACTION_PICK),
    IntentFilterPreset(R.string.pick_activity, R.drawable.apps_fill0, Intent.ACTION_PICK_ACTIVITY),
    IntentFilterPreset(R.string.search, R.drawable.search_fill0, Intent.ACTION_SEARCH),
    IntentFilterPreset(R.string.web_search, R.drawable.search_fill0, Intent.ACTION_WEB_SEARCH),
    IntentFilterPreset(R.string.run, R.drawable.play_arrow_fill0, Intent.ACTION_RUN),
    IntentFilterPreset(R.string.activity_chooser, R.drawable.apps_fill0, Intent.ACTION_CHOOSER),
    IntentFilterPreset(R.string.dial, R.drawable.call_fill0, Intent.ACTION_DIAL),
    IntentFilterPreset(R.string.call, R.drawable.call_fill0, Intent.ACTION_CALL),
    IntentFilterPreset(R.string.call_button, R.drawable.call_fill0, Intent.ACTION_CALL_BUTTON),
    IntentFilterPreset(R.string.answer_call, R.drawable.call_fill0, Intent.ACTION_ANSWER),
    IntentFilterPreset(R.string.install_app, R.drawable.apk_install_fill0, Intent.ACTION_INSTALL_PACKAGE),
    IntentFilterPreset(R.string.uninstall_app, R.drawable.delete_fill0, Intent.ACTION_UNINSTALL_PACKAGE),
    IntentFilterPreset(R.string.choose_file, R.drawable.file_open_fill0, Intent.ACTION_OPEN_DOCUMENT, Intent.CATEGORY_DEFAULT, "*/*"),
    IntentFilterPreset(R.string.choose_folder, R.drawable.file_open_fill0, Intent.ACTION_OPEN_DOCUMENT_TREE),
    IntentFilterPreset(R.string.pick_images, R.drawable.image_fill0, MediaStore.ACTION_PICK_IMAGES),
    IntentFilterPreset(R.string.capture_image, R.drawable.photo_camera_fill0, MediaStore.ACTION_IMAGE_CAPTURE),
    IntentFilterPreset(R.string.capture_image_secure, R.drawable.photo_camera_fill0, MediaStore.ACTION_IMAGE_CAPTURE_SECURE),
    IntentFilterPreset(R.string.capture_motion_photo, R.drawable.image_fill0, MediaStore.ACTION_MOTION_PHOTO_CAPTURE),
    IntentFilterPreset(R.string.capture_motion_photo_secure, R.drawable.image_fill0, MediaStore.ACTION_MOTION_PHOTO_CAPTURE_SECURE),
    IntentFilterPreset(R.string.capture_video, R.drawable.movie_fill0, MediaStore.ACTION_VIDEO_CAPTURE),
    IntentFilterPreset(R.string.still_image_camera, R.drawable.image_fill0, MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
    IntentFilterPreset(R.string.still_image_camera_secure, R.drawable.image_fill0, MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE),
    IntentFilterPreset(R.string.video_camera, R.drawable.photo_camera_fill0, MediaStore.INTENT_ACTION_VIDEO_CAMERA),
    IntentFilterPreset(R.string.record_sound, R.drawable.mic_fill0, MediaStore.Audio.Media.RECORD_SOUND_ACTION),
    IntentFilterPreset(R.string.set_alarm, R.drawable.alarm_fill0, AlarmClock.ACTION_SET_ALARM),
    IntentFilterPreset(R.string.show_alarms, R.drawable.alarm_fill0, AlarmClock.ACTION_SHOW_ALARMS),
    IntentFilterPreset(R.string.set_timer, R.drawable.alarm_fill0, AlarmClock.ACTION_SET_TIMER),
)
