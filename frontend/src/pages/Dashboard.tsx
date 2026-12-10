import { Link } from "react-router-dom";
import { api } from "../api/service";
import { PageTitle, rub, State, useLoad } from "../components/Common";

export function Dashboard() {
  const account = useLoad(api.account);

  return (
    <>
      <PageTitle title="Главная" />
      <State {...account} />

      {account.data && (
        <section className="card">
          <p>К оплате: <b>{rub(account.data.balance)}</b></p>
          <p>Последние показания: <b>{account.data.lastReading} кВт·ч</b></p>
          <p>Текущий тариф: <b>{rub(account.data.tariff)} за кВт·ч</b></p>
          <p className="actions">
            <Link className="button-link" to="/readings">Передать показания</Link>
            <Link className="button-link" to="/bills">Перейти к платежам</Link>
          </p>
        </section>
      )}
    </>
  );
}
