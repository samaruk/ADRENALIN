package bd.com.ADRENALIN.view.fragment;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.text.InputType;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;

import java.util.HashMap;
import java.util.Map;
import android.widget.RadioButton;

import bd.com.ADRENALIN.R;
import bd.com.ADRENALIN.network.ApiCallback;
import bd.com.ADRENALIN.network.RetrofitClient;
import bd.com.ADRENALIN.pojo.ApiGenericResponse;
import bd.com.ADRENALIN.pojo.ResponseJson;
import bd.com.ADRENALIN.view.activity.SignInActivity;
import bd.com.ADRENALIN.pojo.User;
import bd.com.ADRENALIN.util.AppUtils;
import bd.com.ADRENALIN.util.LOG;
import bd.com.ADRENALIN.view.activity.PasswordUpdateActivity;
import butterknife.BindView;
import butterknife.ButterKnife;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Created by mahfuz on 7/10/17.
 */

public class UserProfileFragment extends BaseFragment {

    private static final String TAG = UserProfileFragment.class.getName();
    private Context context;

    @BindView(R.id.input_name)
    EditText etName;
    @BindView(R.id.input_email)
    EditText etEmail;
    @BindView(R.id.input_phone)
    EditText etPhone;
    @BindView(R.id.btn_update)
    Button btnUpdate;
    @BindView(R.id.btn_update_password)
    Button btnUpdatePassword;
    @BindView(R.id.btn_delete_account)
    Button btnDeleteAccount;
    @BindView(R.id.rbMale)
    RadioButton rbMale;
    @BindView(R.id.rbFemale)
    RadioButton rbFemale;

    User userToRegister;

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_user_profile, container, false);
        ButterKnife.bind(this, rootView);
        return rootView;
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        context = getActivity();

        //TODO:
        // Set existing user data to UI
        // See if update works


        setExistingUserDataToUI();
    }

    public void setExistingUserDataToUI() {
        User user = getPrefManager().getUserInfo();
        LOG.e(TAG, user.toString());
        if (user != null) {
            etName.setText(user.getName());
            etEmail.setText(user.getEmail());
            etPhone.setText(user.getPhone());
            if (user.getGenderId() == 1)
                rbMale.setChecked(true);
            else
                rbFemale.setChecked(true);

        }

        btnUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateUserProfile();
            }
        });

        btnDeleteAccount.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDeleteAccount();
            }
        });

        btnUpdatePassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(context, PasswordUpdateActivity.class));
                AppUtils.startActivityAnimation(getActivity());
            }
        });
    }

    /** Google Play: the account can be deleted in the app. The password is asked again; see AccountDeletion on the server. */
    private void confirmDeleteAccount() {
        final EditText password = new EditText(context);
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setTypeface(android.graphics.Typeface.DEFAULT); // a password box falls back to monospace
        password.setHint(R.string.hint_delete_account_password);
        LinearLayout box = new LinearLayout(context);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, 0, pad, 0);
        box.addView(password, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        final AlertDialog dialog = new AlertDialog.Builder(context, R.style.AppTheme_Dark_Dialog)
                .setTitle(R.string.lbl_delete_account_title)
                .setMessage(R.string.lbl_delete_account_text)
                .setView(box)
                .setNegativeButton(R.string.btn_no, null)
                .setPositiveButton(R.string.btn_delete, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = password.getText().toString();
            if (value.isEmpty()) {
                password.setError(getString(R.string.err_delete_account_password));
                return;
            }
            dialog.dismiss();
            deleteAccount(value);
        }));
        dialog.show();
    }

    private void deleteAccount(String password) {
        User user = getPrefManager().getUserInfo();
        if (user == null) return;
        btnDeleteAccount.setEnabled(false);
        Map<String, String> body = new HashMap<>();
        body.put("UserId", user.getId());
        body.put("Password", password);
        RetrofitClient.getApiService(context).deleteAccount(body).enqueue(new ApiCallback<ResponseJson>(context,
                new Callback<ResponseJson>() {
                    @Override
                    public void onResponse(Call<ResponseJson> call, Response<ResponseJson> response) {
                        if (getActivity() == null) return;
                        btnDeleteAccount.setEnabled(true);
                        ResponseJson result = response.body();
                        if (result == null || result.getIsError()) {
                            showMsg(result != null && result.getMsg() != null ? result.getMsg() : getString(R.string.err_server));
                            return;
                        }
                        // Signed out as after Log Out, then back to the sign-in screen
                        getPrefManager().clearPrefManager();
                        android.widget.Toast.makeText(context, R.string.lbl_account_deleted, android.widget.Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(context, SignInActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        getActivity().finish();
                    }

                    @Override
                    public void onFailure(Call<ResponseJson> call, Throwable t) {
                        if (getActivity() == null) return;
                        btnDeleteAccount.setEnabled(true);
                        showMsg(getString(R.string.err_network));
                    }
                }));
    }

    public void updateUserProfile() {
        if (!validate()) return;

        btnUpdate.setEnabled(false);

        String name = etName.getText().toString();
        String email = etEmail.getText().toString();
        String phone = etPhone.getText().toString();
        int gender = rbMale.isChecked() ? 1 : 2;

        userToRegister = new User().withId(getPrefManager().getUserInfo().getId())
                .withName(name).withEmail(email)
                .withPhone(phone).withGenderId(gender);


        RetrofitClient.getApiService(context).userUpdate(userToRegister).enqueue(new ApiCallback<ApiGenericResponse>(context,
                new Callback<ApiGenericResponse>() {
                    @Override
                    public void onResponse(Call<ApiGenericResponse> call, Response<ApiGenericResponse> response) {
                        ApiGenericResponse apiGenericResponse = response.body();
                        if (apiGenericResponse != null) {
//                            LOG.e(TAG, apiGenericResponse.toString());
                            if (!apiGenericResponse.isIsError())
                                onUpdateSuccess(apiGenericResponse);
                            else
                                onUpdateFailed(apiGenericResponse);
                        } else
                            onUpdateFailed(null);
                    }

                    @Override
                    public void onFailure(Call<ApiGenericResponse> call, Throwable t) {
                    }
                }));
    }

    public void onUpdateSuccess(ApiGenericResponse apiGenericResponse) {
        btnUpdate.setEnabled(true);
        storeUserToPref(userToRegister);
        showMsg("Profile Updated Successfully");
    }

    private void storeUserToPref(User user) {
        getPrefManager().setUserInfo(user);
    }

    public void onUpdateFailed(ApiGenericResponse apiGenericResponse) {
        if (apiGenericResponse != null)
            showMsg(apiGenericResponse.getMsg());
        btnUpdate.setEnabled(true);
    }


    public boolean validate() {
        boolean valid = true;

        String name = etName.getText().toString();
        String email = etEmail.getText().toString();
        String phone = etPhone.getText().toString();

        if (name.isEmpty() || name.length() < 3) {
            etName.setError(getString(R.string.err_name));
            valid = false;
        } else {
            etName.setError(null);
        }

        // The email is read-only here, and an account opened with a mobile number only has none
        if (!email.isEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.err_email));
            valid = false;
        } else {
            etEmail.setError(null);
        }

        // The mobile number may be left empty only when the account has an email (as on the sign-up screen)
        if (phone.isEmpty() ? email.isEmpty() : !phone.matches("[0-9]{8,15}")) {
            etPhone.setError(getString(phone.isEmpty() ? R.string.err_phone_sign_in : R.string.err_phone_digits));
            valid = false;
        } else {
            etPhone.setError(null);
        }

//        if (password.isEmpty() || password.length() < 6) {
//            etPassword.setError(getString(R.string.err_password));
//            valid = false;
//        } else {
//            etPassword.setError(null);
//        }
//
//        if (reEnterPassword.isEmpty() || reEnterPassword.length() < 6 || !(reEnterPassword.equals(password))) {
//            etReEnterPassword.setError(getString(R.string.err_password_re));
//            valid = false;
//        } else {
//            etReEnterPassword.setError(null);
//        }

        return valid;
    }

}
