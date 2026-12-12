package com.nnk.chessena.ui.components;

/**
 * Bọc giá trị phát qua LiveData chỉ để xử lý MỘT lần (ví dụ phát âm thanh),
 * tránh bị phát lại khi Activity tạo lại.
 */
public class Event<T> {
    private final T content;
    private boolean handled = false;

    public Event(T content) {
        this.content = content;
    }

    /** Trả về nội dung nếu chưa xử lý, ngược lại trả về null. */
    public T getContentIfNotHandled() {
        if (handled) return null;
        handled = true;
        return content;
    }
}
