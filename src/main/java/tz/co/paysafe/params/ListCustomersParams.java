package tz.co.paysafe.params;

public final class ListCustomersParams extends ListParams<ListCustomersParams> {
  private String search;

  public ListCustomersParams search(String v) {
    this.search = v;
    return this;
  }

  public String getSearch() {
    return search;
  }
}
