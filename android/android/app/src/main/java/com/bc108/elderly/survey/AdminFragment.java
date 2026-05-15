package com.bc108.elderly.survey;

/**
 * 管理端 - 问卷管理后台
 * 加载问卷列表、编辑、分析、账号管理等功能
 */
public class AdminFragment extends BaseWebViewFragment {

    @Override
    protected String getStartUrl() {
        return "https://bc108.com/survey/admin/login";
    }
}
