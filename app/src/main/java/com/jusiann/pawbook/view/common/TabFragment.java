package com.jusiann.pawbook.view.common;

import androidx.fragment.app.Fragment;

public abstract class TabFragment extends Fragment {
    protected TabFragment(int layoutRes) {
        super(layoutRes);
    }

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
}
