package com.yupi.aicodehelper.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.aicodehelper.entity.SkillConfig;

public interface SkillService extends IService<SkillConfig> {

    /** 创建 Skill，自动关联当前用户 */
    SkillConfig create(SkillConfig cfg);

    /** 更新 Skill（校验归属），触发 registry.reload */
    SkillConfig update(SkillConfig cfg);

    /** 删除 Skill + 关联文档 + 触发 registry.remove */
    void deleteSkill(Long id);
}
