package cn.jpush.android.api;

import java.util.Set;

@Deprecated
public interface TagAliasCallback {
	 /**
     * @Param: responseCode
     * @Param: alias. the original alias user set
     * @Param: tags. the original tags user set
     */
     void gotResult(int responseCode, String alias, Set<String> tags);
}
