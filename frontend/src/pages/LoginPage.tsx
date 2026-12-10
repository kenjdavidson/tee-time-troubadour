import CreateProfileView from '../components/CreateProfileView'

type Props = React.ComponentProps<typeof CreateProfileView>

function LoginPage(props: Props) {
  return <CreateProfileView {...props} />
}

export default LoginPage
