package com.mobappdev.spotfix.data;

import androidx.annotation.StringRes;

public interface DataCallback<T> {

    void onSuccess(T result);

    void onError(@StringRes int messageRes);
}
