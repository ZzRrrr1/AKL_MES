package com.ktg.mes.dv.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ktg.common.annotation.Excel;

import java.util.Date;

/**
 * 设备保养记录导出对象
 */
public class DvMaintenRecordExport {

    @Excel(name = "流水号")
    private Long recordId;

    @Excel(name = "设备编码")
    private String machineryCode;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "计划时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date maintenTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "实际时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date actualTime;

    @Excel(name = "保养内容")
    private String subjectContent;

    @Excel(name = "保养类型")
    private String cycleType;

    @Excel(name = "保养单位")
    private String deptName;

    @Excel(name = "保养人")
    private String nickName;

    @Excel(name = "备注")
    private String remark;

    @Excel(name = "完成说明")
    private String completeDesc;

    @Excel(name = "设备全称")
    private String machineryName;

    @Excel(name = "设备型号")
    private String machinerySpec;

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public String getMachineryCode() { return machineryCode; }
    public void setMachineryCode(String machineryCode) { this.machineryCode = machineryCode; }
    public Date getMaintenTime() { return maintenTime; }
    public void setMaintenTime(Date maintenTime) { this.maintenTime = maintenTime; }
    public Date getActualTime() { return actualTime; }
    public void setActualTime(Date actualTime) { this.actualTime = actualTime; }
    public String getSubjectContent() { return subjectContent; }
    public void setSubjectContent(String subjectContent) { this.subjectContent = subjectContent; }
    public String getCycleType() { return cycleType; }
    public void setCycleType(String cycleType) { this.cycleType = cycleType; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public String getNickName() { return nickName; }
    public void setNickName(String nickName) { this.nickName = nickName; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getCompleteDesc() { return completeDesc; }
    public void setCompleteDesc(String completeDesc) { this.completeDesc = completeDesc; }
    public String getMachineryName() { return machineryName; }
    public void setMachineryName(String machineryName) { this.machineryName = machineryName; }
    public String getMachinerySpec() { return machinerySpec; }
    public void setMachinerySpec(String machinerySpec) { this.machinerySpec = machinerySpec; }
}
