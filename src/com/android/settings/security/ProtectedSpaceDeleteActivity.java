package com.android.settings.security;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.RemoteException;
import android.os.UserHandle;
import android.os.UserManager;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.android.settings.R;
import com.android.settings.SetupWizardUtils;
import com.android.settings.ext.ExtSettingControllerHelper;
import com.android.settings.password.ChooseLockSettingsHelper;
import com.google.android.setupcompat.template.FooterBarMixin;
import com.google.android.setupcompat.template.FooterButton;
import com.google.android.setupdesign.GlifLayout;
import com.google.android.setupdesign.util.ThemeHelper;

/**
 * In the protected space: delete it. The Users screen, which could do that, is hidden there.
 * Asks for the space's PIN, then removes this user and goes back to the main space.
 */
public class ProtectedSpaceDeleteActivity extends Activity {
    private static final String TAG = ProtectedSpaceDeleteActivity.class.getSimpleName();
    private static final int REQ_CODE_CONFIRM = 1;

    // a PIN prompt is up: a second tap on Delete doesn't open another
    private boolean mAsked;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        setTheme(SetupWizardUtils.getTheme(this, getIntent()));
        ThemeHelper.trySetDynamicColor(this);

        if (!ExtSettingControllerHelper.isProtectedSpaceUser(this)) {
            finish();
            return;
        }

        var layout = new GlifLayout(this);
        layout.setIcon(getDrawable(R.drawable.ic_delete));
        layout.setHeaderText(R.string.protected_space_delete_title);
        DuressPasswordActivity.adjustDescriptionStyle(layout);
        layout.setDescriptionText(R.string.protected_space_delete_description);
        layout.getMixin(FooterBarMixin.class).setPrimaryButton(
                new FooterButton.Builder(this)
                        .setText(R.string.protected_space_delete_button)
                        .setButtonType(FooterButton.ButtonType.NEXT)
                        .setListener(v -> askForPin())
                        .setTheme(com.google.android.setupdesign.R.style.SudGlifButton_Primary)
                        .build());
        setContentView(layout);
    }

    private void askForPin() {
        if (mAsked) {
            return;
        }
        var b = new ChooseLockSettingsHelper.Builder(this);
        b.setRequestCode(REQ_CODE_CONFIRM);
        b.setTitle(getText(R.string.protected_space_delete_title));
        b.setForegroundOnly(true);
        mAsked = b.show();
        if (!mAsked) {
            // no screen lock in this space: ask once more instead
            var d = new AlertDialog.Builder(this);
            d.setMessage(R.string.protected_space_delete_description);
            d.setPositiveButton(R.string.protected_space_delete_button, (dialog, which) -> delete());
            d.setNegativeButton(android.R.string.cancel, null);
            d.show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        mAsked = false;
        if (requestCode == REQ_CODE_CONFIRM && resultCode == RESULT_OK) {
            delete();
        }
    }

    private void delete() {
        // checked again: the PIN prompt was in between
        if (!ExtSettingControllerHelper.isProtectedSpaceUser(this)) {
            finish();
            return;
        }
        UserManager um = getSystemService(UserManager.class);
        if (um.getUserSwitchability() != UserManager.SWITCHABILITY_STATUS_OK) {
            Toast.makeText(this, R.string.protected_space_delete_not_now, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            // removed once the phone has left it, as the Users screen does for "delete myself"
            int res = um.removeUserWhenPossible(UserHandle.of(UserHandle.myUserId()),
                    /* overrideDevicePolicy= */ false);
            if (!UserManager.isRemoveResultSuccessful(res)) {
                Log.e(TAG, "removeUserWhenPossible: " + res);
                Toast.makeText(this, R.string.protected_space_delete_not_now,
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (!ActivityManager.getService().switchUser(UserHandle.USER_SYSTEM)) {
                // still here, and deleted as soon as the phone leaves this space or restarts
                Log.e(TAG, "switch to the main space refused");
                Toast.makeText(this, R.string.protected_space_delete_pending,
                        Toast.LENGTH_LONG).show();
            }
        } catch (RemoteException e) {
            Log.e(TAG, "can't leave the protected space", e);
        }
        finish();
    }
}
