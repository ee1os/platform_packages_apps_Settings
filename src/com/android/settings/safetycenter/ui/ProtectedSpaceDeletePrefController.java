package com.android.settings.safetycenter.ui;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;
import com.android.settings.ext.ExtSettingControllerHelper;
import com.android.settings.security.ProtectedSpaceDeleteActivity;

/** In the protected space: the way to delete it, since its Users screen is hidden. */
public class ProtectedSpaceDeletePrefController extends BasePreferenceController {

    public ProtectedSpaceDeletePrefController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return ExtSettingControllerHelper.isProtectedSpaceUser(mContext)
                ? AVAILABLE : DISABLED_FOR_USER;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!TextUtils.equals(preference.getKey(), getPreferenceKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        mContext.startActivity(new Intent(mContext, ProtectedSpaceDeleteActivity.class));
        return true;
    }
}
