package com.engage.segment.document;

public class SegmentRule {

    private String type;
    private String field;
    private String operator;
    private String value;
    private Integer withinDays;
    private Integer minCount;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public Integer getWithinDays() { return withinDays; }
    public void setWithinDays(Integer withinDays) { this.withinDays = withinDays; }
    public Integer getMinCount() { return minCount; }
    public void setMinCount(Integer minCount) { this.minCount = minCount; }
}
