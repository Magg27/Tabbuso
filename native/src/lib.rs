use std::ffi::c_void;
mod batch;

fn layout(available: i32, maximum: i32, rows: i32, adaptive: i32, divisor: i32) -> i64 {
    let available = available.max(0);
    let count = if maximum <= 0 { available } else { available.min(maximum) };
    if count == 0 {
        return 0;
    }
    let basis = if maximum <= 0 { available } else { maximum };
    let limit = if adaptive != 0 { (basis / divisor.max(1)).max(1) } else { rows.max(1) };
    let columns = 1 + (count - 1) / limit;
    let actual_rows = 1 + (count - 1) / columns;
    ((columns as i64) << 32) | actual_rows as i64
}

#[unsafe(no_mangle)]
pub extern "C" fn tabbuso_abi_version() -> i32 {
    2
}

#[unsafe(no_mangle)]
pub extern "C" fn tabbuso_layout(available: i32, maximum: i32, rows: i32, adaptive: i32, divisor: i32) -> i64 {
    layout(available, maximum, rows, adaptive, divisor)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_magg27_tabbuso_JniBackend_abiNative(_: *mut c_void, _: *mut c_void) -> i32 {
    tabbuso_abi_version()
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_magg27_tabbuso_JniBackend_layoutNative(_: *mut c_void, _: *mut c_void, available: i32, maximum: i32, rows: i32, adaptive: i32, divisor: i32) -> i64 {
    tabbuso_layout(available, maximum, rows, adaptive, divisor)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn unpack(value: i64) -> (i32, i32) {
        ((value >> 32) as i32, value as i32)
    }

    #[test]
    fn fixed_rows() {
        assert_eq!(unpack(layout(101, 0, 20, 0, 5)), (6, 17));
        assert_eq!(unpack(layout(500, 80, 40, 0, 5)), (2, 40));
    }

    #[test]
    fn adaptive_rows() {
        assert_eq!(unpack(layout(500, 0, 40, 1, 5)), (5, 100));
        assert_eq!(unpack(layout(101, 1000, 40, 1, 5)), (1, 101));
    }

    #[test]
    fn empty_and_invalid() {
        assert_eq!(layout(0, 0, 40, 0, 5), 0);
        assert_eq!(layout(-1, 0, 40, 0, 5), 0);
        assert_eq!(unpack(layout(10, 0, 0, 0, 0)), (10, 1));
        assert_eq!(unpack(layout(10, 0, 40, 1, 0)), (1, 10));
        assert_eq!(unpack(layout(i32::MAX, 0, 2, 0, 5)), (1073741824, 2));
    }
}
