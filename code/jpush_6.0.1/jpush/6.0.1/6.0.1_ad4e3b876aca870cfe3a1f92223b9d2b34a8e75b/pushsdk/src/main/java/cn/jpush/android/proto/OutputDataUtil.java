// Copyright (c) 1999-2004 Brian Wellington (bwelling@xbill.org)

package cn.jpush.android.proto;

import java.math.BigInteger;

import cn.jpush.android.helper.Logger;


/**
 * A class for rendering DNS messages.
 *
 * @author Brian Wellington
 */


public class OutputDataUtil {
private static final String TAG = "OutputDataUtil";
private byte [] array;
private int pos;
private int saved_pos;

/**
 * Create a new DNSOutput with a specified size.
 * @param size The initial size
 */
public OutputDataUtil(int size) {
	array = new byte[size];
	pos = 0;
	saved_pos = -1;
}

/**
 * Create a new DNSOutput
 */
public OutputDataUtil() {
	this(32);
}

/**
 * Returns the current position.
 */
public int
current() {
	return pos;
}

private void
check(long val, int bits) {
	 long max = 1;
	max <<= bits;
	if (val < 0 || val > max) {
		Logger.w(TAG,val + " out of range for " +
				bits + " bit value max:"+max);
	}
}

private void
need(int n) {
	if (array.length - pos >= n) {
		return;
	}
	int newsize = array.length * 2;
	if (newsize < pos + n) {
		newsize = pos + n;
	}
	byte [] newarray = new byte[newsize];
	System.arraycopy(array, 0, newarray, 0, pos);
	array = newarray;
}

/**
 * Resets the current position of the output stream to the specified index.
 * @param index The new current position.
 * @throws IllegalArgumentException The index is not within the output.
 */
public void
jump(int index) {
	if (index > pos) {
		throw new IllegalArgumentException("cannot jump past " +
						   "end of data");
	}
	pos = index;
}

/**
 * Saves the current state of the output stream.
 * @throws IllegalArgumentException The index is not within the output.
 */
public void
save() {
	saved_pos = pos;
}

/**
 * Restores the input stream to its state before the call to {@link #save}.
 */
public void
restore() {
	if (saved_pos < 0) {
		throw new IllegalStateException("no previous state");
	}
	pos = saved_pos;
	saved_pos = -1;
}

/**
 * Writes an unsigned 8 bit value to the stream.
 * @param val The value to be written
 */
public void
writeU8(int val) {
	check(val, 8);
	need(1);
	array[pos++] = (byte)(val & 0xFF);
}

/**
 * Writes an unsigned 8 bit value to the specified position in the stream.
 * @param val The value to be written
 * @param where The position to write the value.
 */
public void
writeU8At(int val, int where) {
	check(val, 8);
	if (where > pos - 1)
		throw new IllegalArgumentException("cannot write past " +
				"end of data");
	array[where] = (byte)(val & 0xFF);
}

/**
 * Writes an unsigned 16 bit value to the stream.
 * @param val The value to be written
 */
public void
writeU16(int val) {
	check(val, 16);
	need(2);
	array[pos++] = (byte)((val >>> 8) & 0xFF);
	array[pos++] = (byte)(val & 0xFF);
}

/**
 * Writes an unsigned 16 bit value to the specified position in the stream.
 * @param val The value to be written
 * @param where The position to write the value.
 */
public void
writeU16At(int val, int where) {
	check(val, 16);
	if (where > pos - 2)
		throw new IllegalArgumentException("cannot write past " +
						   "end of data");
	array[where++] = (byte)((val >>> 8) & 0xFF);
	array[where++] = (byte)(val & 0xFF);
}

/**
 * Writes an unsigned 32 bit value to the stream.
 * @param val The value to be written
 */
public void
writeU32(long val) {
	check(val, 32);
	need(4);
	array[pos++] = (byte)((val >>> 24) & 0xFF);
	array[pos++] = (byte)((val >>> 16) & 0xFF);
	array[pos++] = (byte)((val >>> 8) & 0xFF);
	array[pos++] = (byte)(val & 0xFF);
}
	public void writeU32At(long val,int where) {
		check(val, 32);
		if (where > pos - 4)
			throw new IllegalArgumentException("cannot write past " +
					"end of data");
		array[where++] = (byte)((val >>> 24) & 0xFF);
		array[where++] = (byte)((val >>> 16) & 0xFF);
		array[where++] = (byte)((val >>> 8) & 0xFF);
		array[where++] = (byte)(val & 0xFF);
	}

	/**
	 * Encode a ZigZag-encoded 32-bit value.  ZigZag encodes signed integers
	 * into values that can be efficiently encoded with varint.  (Otherwise,
	 * negative values must be sign-extended to 64 bits to be varint encoded,
	 * thus always taking 10 bytes on the wire.)
	 *
	 * @param n A signed 32-bit integer.
	 * @return An unsigned 32-bit integer, stored in a signed int because
	 *         Java has no explicit unsigned support.
	 */
	public static int encodeZigZag32(final int n) {
		// Note:  the right-shift must be arithmetic
		return (n << 1) ^ (n >> 31);
	}

	/**
	 * Encode a ZigZag-encoded 64-bit value.  ZigZag encodes signed integers
	 * into values that can be efficiently encoded with varint.  (Otherwise,
	 * negative values must be sign-extended to 64 bits to be varint encoded,
	 * thus always taking 10 bytes on the wire.)
	 *
	 * @param n A signed 64-bit integer.
	 * @return An unsigned 64-bit integer, stored in a signed int because
	 *         Java has no explicit unsigned support.
	 */
	public static long encodeZigZag64(final long n) {
		// Note:  the right-shift must be arithmetic
		return (n << 1) ^ (n >> 63);
	}

	/**
	 * Writes an unsigned 64 bit value to the stream.
	 * @param val The value to be written
	 */
	private static final BigInteger TWO_64 = BigInteger.ONE.shiftLeft(64);
	public void writeU64(long val) {
//		check(val, 64);
		long value = val;//encodeZigZag64(val);
		need(8);
//		while (true) {
//			if ((value & ~0x7FL) == 0) {
//				array[pos++] = (byte)value;
//				return;
//			} else {
//				array[pos++] = (byte)(((int)value & 0x7F) | 0x80);
//				value >>>= 7;
//			}
//		}
		array[pos++] = (byte)((value >>> 56) & 0xFFL);
		array[pos++] = (byte)((value >>> 48) & 0xFFL);
		array[pos++] = (byte)((value >>> 40) & 0xFFL);
		array[pos++] = (byte)((value >>> 32) & 0xFFL);
		array[pos++] = (byte)((value >>> 24) & 0xFFL);
		array[pos++] = (byte)((value >>> 16) & 0xFFL);
		array[pos++] = (byte)((value >>> 8) & 0xFFL);
		array[pos++] = (byte)(value & 0xFFL);
	}
	/**
	 * for chang uid
	 * */
	public void writeU64At(long value,int where) {
		array[where++] = (byte)((value >>> 56) & 0xFFL);
		array[where++] = (byte)((value >>> 48) & 0xFFL);
		array[where++] = (byte)((value >>> 40) & 0xFFL);
		array[where++] = (byte)((value >>> 32) & 0xFFL);
		array[where++] = (byte)((value >>> 24) & 0xFFL);
		array[where++] = (byte)((value >>> 16) & 0xFFL);
		array[where++] = (byte)((value >>> 8) & 0xFFL);
		array[where++] = (byte)(value & 0xFFL);
	}
	/** Write a little-endian 16-bit integer. */
	public void writeRawLittleEndian16(final int value){
		array[pos++] = (byte) ((value      ) & 0xFF);
		array[pos++] = (byte)((value >>  8) & 0xFF);
	}

	/** Write a little-endian 32-bit integer. */
	public void writeRawLittleEndian32(final int value){
		array[pos++] = (byte) ((value      ) & 0xFF);
		array[pos++] = (byte)((value >>  8) & 0xFF);
		array[pos++] = (byte) ((value >> 16) & 0xFF);
		array[pos++] = (byte)((value >> 24) & 0xFF);
	}

	/** Write a little-endian 64-bit integer. */
	public void writeRawLittleEndian64(final long value){
		array[pos++] = (byte) ((int)(value      ) & 0xFF);
		array[pos++] = (byte) ((int)(value >>  8) & 0xFF);
		array[pos++] = (byte) ((int)(value >> 16) & 0xFF);
		array[pos++] = (byte) ((int)(value >> 24) & 0xFF);
		array[pos++] = (byte) ((int)(value >> 32) & 0xFF);
		array[pos++] = (byte) ((int)(value >> 40) & 0xFF);
		array[pos++] = (byte) ((int)(value >> 48) & 0xFF);
		array[pos++] = (byte) ((int)(value >> 56) & 0xFF);
	}
/**
 * Writes a byte array to the stream.
 * @param b The array to write.
 * @param off The offset of the array to start copying data from.
 * @param len The number of bytes to write.
 */
public void
writeByteArray(byte [] b, int off, int len) {
	need(len);
	System.arraycopy(b, off, array, pos, len);
	pos += len;
}
	/**
	 * Writes a byte array to the stream.
	 * @param b The array to write.
	 */
	public void
	writeByteArrayincludeLength(byte [] b) {
		writeU16(b.length);
		writeByteArray(b, 0, b.length);
	}
/**
 * Writes a byte array to the stream.
 * @param b The array to write.
 */
public void
writeByteArray(byte [] b) {
	writeByteArray(b, 0, b.length);
}

/**
 * Writes a counted string from the stream.  A counted string is a one byte
 * value indicating string length, followed by bytes of data.
 * @param s The string to write.
 */
public void
writeCountedString(byte [] s) {
	if (s.length > 0xFF) {
		throw new IllegalArgumentException("Invalid counted string");
	}
	need(1 + s.length);
	array[pos++] = (byte)(s.length & 0xFF);
	writeByteArray(s, 0, s.length);
}

/**
 * Returns a byte array containing the current contents of the stream.
 */
public byte []
toByteArray() {
	byte [] out = new byte[pos];
	System.arraycopy(array, 0, out, 0, pos);
	return out;
}

public void writeString(String str){
	byte[] b = JPushPackageInfoUtils.stringToUtf8Bytes(str);
	writeU16(b.length);
	writeByteArray(b, 0, b.length);
}

}
