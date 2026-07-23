package cn.jpush.android.localnotify;

public class LocalNotificationDBData {

	private long ln_id = 0 ;
	private int ln_count = 0 ; 
	private int ln_remove = 0 ; // remove 1 other 0 
	private int ln_type = 0 ; // push stop 0 other 1
	private String ln_extra = "" ;
	private long ln_trigger_time = 0L;
	private long ln_add_time = 0L;
	
	public LocalNotificationDBData() {
		this.ln_id = 0 ;
		this.ln_count = 0 ;
		this.ln_remove = 0 ;
		this.ln_type = 0 ;
		this.ln_extra = "" ;
		this.ln_trigger_time = 0L;
		this.ln_add_time = 0L;
	}
	
	public long getLn_id() {
		return ln_id;
	}
	public void setLn_id(long ln_id) {
		this.ln_id = ln_id;
	}
	public int getLn_count() {
		return ln_count;
	}
	public void setLn_count(int ln_count) {
		this.ln_count = ln_count;
	}
	public int getLn_remove() {
		return ln_remove;
	}
	public void setLn_remove(int ln_remove) {
		this.ln_remove = ln_remove;
	}
	public int getLn_type() {
		return ln_type;
	}

	public void setLn_type(int ln_type) {
		this.ln_type = ln_type;
	}

	public String getLn_extra() {
		return ln_extra;
	}
	public void setLn_extra(String ln_extra) {
		this.ln_extra = ln_extra;
	}
	public long getLn_add_time() {
		return ln_add_time;
	}
	public void setLn_add_time(long ln_add_time) {
		this.ln_add_time = ln_add_time;
	}

	public long getLn_trigger_time() {
		return ln_trigger_time;
	}

	public void setLn_trigger_time(long ln_trigger_time) {
		this.ln_trigger_time = ln_trigger_time;
	}

	@Override
	public String toString() {
		return "LocalNotificationDBData [ln_id=" + ln_id + ", ln_count="
				+ ln_count + ", ln_remove=" + ln_remove + ", ln_type="
				+ ln_type + ", ln_extra=" + ln_extra + ", ln_trigger_time="
				+ ln_trigger_time + ", ln_add_time=" + ln_add_time + "]";
	}

	
	
}
