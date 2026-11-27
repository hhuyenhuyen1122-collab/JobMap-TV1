package com.jobmap;

import androidx.appcompat.app.AppCompatActivity;

import com.jobmap.core.util.InsetsUtil;

/** Mọi Activity kế thừa lớp này để không bị thanh trạng thái / thanh điều hướng của máy đè lên. */
public abstract class BaseActivity extends AppCompatActivity {

    /** MainActivity trả false vì BottomNavigationView tự chừa phần đáy. */
    protected boolean padBottom() {
        return true;
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        InsetsUtil.apply(findViewById(android.R.id.content), padBottom());
    }
}