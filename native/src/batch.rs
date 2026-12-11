use std::ffi::c_void;
use std::mem::{size_of, transmute};

const STRIDE: usize = 8;
const MAX_PLAYERS: i32 = 65_536;

fn ping_icon(ping: i32) -> i32 {
    match ping {
        ..=-1 => 5,
        0..=149 => 0,
        150..=299 => 1,
        300..=599 => 2,
        600..=999 => 3,
        _ => 4,
    }
}

fn batch(records: &mut [i32], count: i32, rows: i32) -> i64 {
    if !(0..=MAX_PLAYERS).contains(&count) || records.len() < count as usize * STRIDE {
        return -1;
    }
    let result = super::layout(count, 0, rows, 0, 1);
    if count == 0 {
        return result;
    }
    let actual_rows = result as i32;
    for (index, record) in records[..count as usize * STRIDE].chunks_exact_mut(STRIDE).enumerate() {
        record[4] = index as i32 / actual_rows;
        record[5] = index as i32 % actual_rows;
        record[6] = ping_icon(record[1]);
        record[7] = 0;
    }
    result
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn tabbuso_batch(address: *mut i32, capacity: i64, count: i32, rows: i32) -> i64 {
    if !(0..=MAX_PLAYERS).contains(&count) || capacity < 0 {
        return -1;
    }
    let words = count as usize * STRIDE;
    if capacity < (words * size_of::<i32>()) as i64 {
        return -1;
    }
    if words == 0 {
        return 0;
    }
    if address.is_null() || !address.is_aligned() {
        return -1;
    }
    let records = unsafe { std::slice::from_raw_parts_mut(address, words) };
    batch(records, count, rows)
}

#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_magg27_tabbuso_JniBackend_batchNative(env: *mut *const *const c_void, _: *mut c_void, buffer: *mut c_void, count: i32, rows: i32) -> i64 {
    if env.is_null() || buffer.is_null() {
        return -1;
    }
    let table = unsafe { *env };
    if table.is_null() {
        return -1;
    }
    type Address = unsafe extern "system" fn(*mut *const *const c_void, *mut c_void) -> *mut c_void;
    type Capacity = unsafe extern "system" fn(*mut *const *const c_void, *mut c_void) -> i64;
    let address: Address = unsafe { transmute(*table.add(230)) };
    let capacity: Capacity = unsafe { transmute(*table.add(231)) };
    unsafe { tabbuso_batch(address(env, buffer).cast(), capacity(env, buffer), count, rows) }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn positions_and_ping() {
        let mut records = [0; 5 * STRIDE];
        let pings = [-1, 149, 150, 600, 1000];
        for (i, ping) in pings.into_iter().enumerate() {
            records[i * STRIDE + 1] = ping;
        }
        assert_eq!(batch(&mut records, 5, 2), (3_i64 << 32) | 2);
        for (i, record) in records.chunks_exact(STRIDE).enumerate() {
            assert_eq!(record[4], i as i32 / 2);
            assert_eq!(record[5], i as i32 % 2);
            assert_eq!(record[6], [5, 0, 1, 3, 4][i]);
            assert_eq!(record[1], pings[i]);
        }
    }

    #[test]
    fn bounds() {
        assert_eq!(batch(&mut [], 0, 0), 0);
        assert_eq!(batch(&mut [], 1, 1), -1);
        assert_eq!(batch(&mut [], -1, 1), -1);
        let mut record = [0; STRIDE];
        assert_eq!(unsafe { tabbuso_batch(record.as_mut_ptr(), 31, 1, 1) }, -1);
        assert_eq!(unsafe { tabbuso_batch(std::ptr::null_mut(), 32, 1, 1) }, -1);
    }
}
