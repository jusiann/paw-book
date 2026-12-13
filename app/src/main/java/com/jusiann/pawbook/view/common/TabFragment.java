package com.jusiann.pawbook.view.common;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public abstract class TabFragment extends Fragment {
    private static final String TAG = "Lifecycle";

    protected TabFragment(int layoutRes) {
        super(layoutRes);
    }

    // LIFECYCLE
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        log("onAttach");
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        log("onCreate");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        log("onCreateView");
        return super.onCreateView(inflater, container, savedInstanceState);
    }

    @Override
    public void onStart() {
        super.onStart();
        log("onStart");
    }

    @Override
    public void onResume() {
        super.onResume();
        log("onResume");
    }

    @Override
    public void onPause() {
        log("onPause");
        super.onPause();
    }

    @Override
    public void onStop() {
        log("onStop");
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        log("onDestroyView");
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        log("onDestroy");
        super.onDestroy();
    }

    @Override
    public void onDetach() {
        log("onDetach");
        super.onDetach();
    }

    private void log(String method) {
        Log.d(TAG, getClass().getSimpleName() + " " + method);
    }

    // MESSAGES
    protected boolean isViewAlive() {
        return isAdded() && getView() != null;
    }

    protected void showError(int messageRes) {
        if (getActivity() instanceof BaseActivity)
            ((BaseActivity) getActivity()).showError(messageRes);
    }

    protected void showLoadError(int messageRes) {
        if (getActivity() instanceof BaseActivity)
            ((BaseActivity) getActivity()).showLoadError(messageRes);
    }

    protected void showLoadError(int messageRes, Runnable onRetry) {
        if (getActivity() instanceof BaseActivity)
            ((BaseActivity) getActivity()).showLoadError(messageRes, onRetry);
    }
}
