package app.kanap.data.model

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.kanap.core.R

data class Permission(
    val id: String,
    val minSdk: Int,
    @param:StringRes val nameStringResource: Int,
    @param:StringRes val descriptionStringRes: Int? = null,
    @param:DrawableRes val iconDrawableId: Int,
    @param:StringRes val rationaleStringRes: Int,
)

object PermissionDefinitions {
    @SuppressLint("InlinedApi")
    val localNetwork =
        Permission(
            id = Manifest.permission.ACCESS_LOCAL_NETWORK,
            minSdk = Build.VERSION_CODES.CINNAMON_BUN,
            nameStringResource = R.string.permission_local_network,
            descriptionStringRes = R.string.permission_local_network_summary,
            iconDrawableId = R.drawable.ic_network,
            rationaleStringRes = R.string.permission_local_network_rationale,
        )

    val all: List<Permission> = listOf(localNetwork)
}
