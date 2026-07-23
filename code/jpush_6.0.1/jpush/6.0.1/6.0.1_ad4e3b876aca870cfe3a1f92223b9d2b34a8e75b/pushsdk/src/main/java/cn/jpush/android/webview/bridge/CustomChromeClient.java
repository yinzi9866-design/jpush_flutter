package cn.jpush.android.webview.bridge;

import android.text.TextUtils;
import android.view.View;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.WebView;
import android.widget.ProgressBar;
import android.widget.TextView;

public class CustomChromeClient extends InjectedChromeClient {
    private ProgressBar mPrograssBar;
    private TextView mTitle;

    public CustomChromeClient (String injectedName, Class injectedCls, ProgressBar progressBar, TextView title) {
        super(injectedName, injectedCls);

        mPrograssBar = progressBar;
        mTitle = title;

        if (mPrograssBar != null) {
            mPrograssBar.setMax(100);
        }

        if (mTitle != null) {
            mTitle.setSingleLine(true);
            mTitle.setEllipsize(TextUtils.TruncateAt.END);
        }
    }

    @Override
    public boolean onJsAlert(WebView view, String url, String message, final JsResult result) {
        // to do your work
        return super.onJsAlert(view, url, message, result);
    }

    @Override
    public void onProgressChanged (WebView view, int newProgress) {
        super.onProgressChanged(view, newProgress);
        // to do your work
        if (mPrograssBar != null) {
            if (100 == newProgress) {
                mPrograssBar.setVisibility(View.GONE);
            } else {
                mPrograssBar.setVisibility(View.VISIBLE);
                mPrograssBar.setProgress(newProgress);
            }
        }

        if ((mTitle != null) && (view.getTitle() != null) &&
                (!view.getTitle().equals(mTitle.getText()))) {
            String title = view.getTitle();
            boolean isLinkTitle = title.startsWith("http") || title.startsWith("android-app://") || title.startsWith("file://");
            if(!isLinkTitle) {//非链接标题才展示
                mTitle.setText(view.getTitle());
            }
        }
    }

    @Override
    public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, JsPromptResult result) {
        // to do your work
        return super.onJsPrompt(view, url, message, defaultValue, result);
    }
}
