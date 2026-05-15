package com.bc108.elderly.survey;

/**
 * 居民端 - 问卷填写页面
 * 加载社区养老服务需求调研问卷
 */
public class SurveyFragment extends BaseWebViewFragment {

    @Override
    protected String getStartUrl() {
        return "https://bc108.com/survey/";
    }
}
