package com.trae.pinguan.web.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.Data;

/** 机构管理页新增 / 编辑请求，内部编号由系统生成，不接收前端传值 */
@Data
public class InstitutionSaveRequest {
    @NotBlank
    @Size(max = 200)
    private String name;

    @NotBlank
    @Size(max = 32)
    private String uscc;

    @Size(max = 32)
    private String level;
}
