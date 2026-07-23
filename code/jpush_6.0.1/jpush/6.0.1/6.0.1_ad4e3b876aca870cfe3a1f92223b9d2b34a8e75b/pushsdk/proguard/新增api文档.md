#自定义动态拉起Activity的示例代码1 ，继承DActivity

* 在onCreate方法和onNewIntent方法里调用一下父类方法即可

```CustomActivity

public class CustomActivity extends DActivity{
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
    }
}

```


#自定义动态拉起Activity的示例代码2 ，不继承DActivity

```CustomActivity

public class CustomActivity extends Activity{
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleStart();
    }

    private void handleStart() {
        try {
            if (getIntent() != null){
                 Bundle extras = getIntent().getExtras();
                 JPushInterface.reportWakedData(context,extras,16);
            }
        } catch (Throwable e) {
            Logger.d(TAG, "handle start error#" + e);
        }
        try {
            finish();
        } catch (Throwable e) {
            Logger.d(TAG, "finish error#" + e);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleStart();
    }
}

```





#统计分析 API


### API - reportWakedData
上报被拉起数据，补充接口，特定情况下调用
特定情况：
* 用户想用动态Activity方式，但不想继承我们的DActivity
* 用户使用Account拉起方式

#### 接口定义
```
       reportWakedData(Context context,Bundle bundle,int type)
```

####参数说明

+ context:应用上下文
+ bundle: 透传SDK属性
+ type: 被拉起的方式类型值，取值 ： 8 - Activity方式 ； 16 - Account方式

#### 调用示例

##### 动态Activity方式，未继承DActivity

```
protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getIntent() != null){
            Bundle extras = getIntent().getExtras();
            JPushInterface.reportWakedData(context,extras,8);
        }
    }

protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (getIntent() != null){
            Bundle extras = getIntent().getExtras();
            JPushInterface.reportWakedData(context,extras,8);
        }
}

```

##### Account拉起方式，直接透传addAccount的options参数
```
public Bundle addAccount(AccountAuthenticatorResponse response,
                                 String accountType, String authTokenType,
                                 String[] requiredFeatures, Bundle options)
                throws NetworkErrorException {
            ......
            
            if(options != null){
                JPushInterface.reportWakedData(context,options,16);
            }
            
            return bundle;
        }

```



